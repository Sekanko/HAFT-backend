package pl.neene.haft.common.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class S3Service {
    private static final Duration DEFAULT_URL_TTL = Duration.ofMinutes(15);

    public record PresignedUpload(String url, Map<String, String> headers, Instant expiresAt) {}
    public record StoredObject(long size, String contentType) {}

    private final String bucketName;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Autowired
    public S3Service(
            @Value("${s3.accessKey}") String accessKey,
            @Value("${s3.secretKey}") String secretKey,
            @Value("${s3.bucket}") String bucketName,
            @Value("${s3.api.endpoint}") String apiEndpoint,
            @Value("${s3.region}") String region,
            @Value("${s3.public.endpoint}") String s3PublicEndpoint
            ) {
        AwsBasicCredentials awsBasicCredentials = AwsBasicCredentials.create(accessKey, secretKey);
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(awsBasicCredentials);
        S3Configuration configuration = S3Configuration.builder()
                .pathStyleAccessEnabled(true)
                .build();

        S3Client s3Client = S3Client.builder()
                .endpointOverride(URI.create(apiEndpoint))
                .credentialsProvider(credentialsProvider)
                .region(Region.of(region))
                .serviceConfiguration(configuration)
                .build();

        S3Presigner s3Presigner = S3Presigner.builder()
                .endpointOverride(URI.create(s3PublicEndpoint))
                .credentialsProvider(credentialsProvider)
                .serviceConfiguration(configuration)
                .region(Region.of(region))
                .build();

        this(bucketName, s3Client, s3Presigner);
    }

    public S3Service(String bucketName, S3Client s3Client, S3Presigner s3Presigner) {
          this.bucketName = bucketName;
          this.s3Client = s3Client;
          this.s3Presigner = s3Presigner;
    }

    public void store(byte[] content, String key){
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        RequestBody requestBody = RequestBody.fromBytes(content);

        s3Client.putObject(request, requestBody);
    }

    public void storeWithRollback(byte[] content, String key){
        store(content, key);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) deleteObjectQuietly(key);
            }
        });
    }

    public void deleteAfterCommit(String key){
        if (key == null) return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteObjectQuietly(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteObjectQuietly(key);
            }
        });
    }

    public void deleteObject(String key){
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }

    public String generateUrl(String key){
        return generateUrl(key, DEFAULT_URL_TTL);
    }

    public String generateUrl(String key, Duration ttl){
        if (key == null || key.isBlank()) return null;

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(getObjectRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    public PresignedUpload presignUpload(String key, String contentType, long size, Duration ttl){
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .contentLength(size)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(putObjectRequest)
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(presignRequest);
        Map<String, String> headers = presigned.signedHeaders().entrySet().stream()
                .filter(header -> !header.getKey().equalsIgnoreCase("host"))
                .collect(Collectors.toMap(Map.Entry::getKey, header -> String.join(",", header.getValue())));

        return new PresignedUpload(presigned.url().toString(), headers, presigned.expiration());
    }

    public Optional<StoredObject> head(String key){
        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
        try {
            HeadObjectResponse response = s3Client.headObject(request);
            return Optional.of(new StoredObject(response.contentLength(), response.contentType()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return Optional.empty();
            throw e;
        }
    }

    public byte[] readFirstBytes(String key, long count){
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .range("bytes=0-" + (count - 1))
                .build();

        return s3Client.getObjectAsBytes(request).asByteArray();
    }

    public void deleteObjectQuietly(String key){
        try {
            deleteObject(key);
        } catch (RuntimeException e) {
            log.warn("Failed to delete {} from S3", key, e);
        }
    }
}
