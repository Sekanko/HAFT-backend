package pl.neene.haft.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile(AppProfile.LOCAL)
public class SwaggerConfig {
    private static final String AUTH_SCHEME = "swagger-auth";

    @Bean
    @Order(1)
    public SecurityFilterChain swaggerChain(HttpSecurity http) {
        return http
                .securityMatcher("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/swagger-auth")
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .build();

    }
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("NeeNeApi").version("0.1").description("""
                ## How chat works
            
                - A user connects once over WebSocket and subscribes to their **own** channel:
                  `/topic/user.{userId}.messages`. Individual conversations are not subscribed to.
                - Conversations (rooms) and their participants are stored in the database.
                  Opening a conversation means ordinary REST requests with `{roomId}` in the path.
                - When someone sends a message (`POST /api/chats/{roomId}/message`), the server pushes it
                  to the channel of every participant of the room. The `chatRoomId` field of the message
                  tells which conversation it belongs to.
                - After a disconnect, fetch missed messages with `GET /api/chats/{roomId}/messages`.
            
                ## WebSocket (STOMP)
            
                - Endpoint: `ws://host/ws`
                - `CONNECT` frame header: `Authorization: Bearer <access token>`
                - Subscription: `/topic/user.{ownUserId}.messages`
                - Payload: `ChatMessageResponse`

                ## How file uploads work

                Files are never sent together with a form. The frontend uploads a file first,
                gets its `mediaId`, and then sends only that id (e.g. in `mediaIds` of a post).

                1. `POST /api/media/uploads` with `{ purpose, contentType, size }`
                   → returns `mediaId`, `uploadUrl` and `headers`.
                2. `PUT` the file directly to `uploadUrl` with the `Content-Type` from `headers`.
                   Do **not** add the `Authorization` header. The link is valid for 10 minutes.
                3. `POST /api/media/{mediaId}/complete` → the server checks the file and returns `MediaInfo`.
                4. Send the `mediaId` in the form (`avatarMediaId`, `mediaIds`, `imageMediaId`, `dataMediaId`).

                | purpose | allowed types | used in |
                |---|---|---|
                | `AVATAR` | JPEG, PNG, GIF, WebP | profile edit `avatarMediaId` |
                | `GROUP_AVATAR` | JPEG, PNG, GIF, WebP | group `avatarMediaId` |
                | `POST_ATTACHMENT` | images, MP4, WebM | post `mediaIds` |
                | `CHAT_ATTACHMENT` | images, MP4, WebM | message `mediaIds` |
                | `PATTERN_IMAGE` | JPEG, PNG, WebP | pattern `imageMediaId` |
                | `PATTERN_DATA` | JSON | pattern `dataMediaId` |

                Rules:
                - Size limits: images 10 MB, videos 200 MB, JSON 10 MB. Max 10 attachments per post or message.
                - A file can be used only once. Files not used anywhere within 24 hours are deleted.
                - File URLs expire (images 15 min, videos 2 h). Never store URLs, store ids
                  and fetch the data again to get fresh links.
                - Use `kind` (`IMAGE`, `VIDEO`, `DATA`) of `MediaInfo` to choose between `<img>` and `<video>`.
                """))
                .components(new Components().addSecuritySchemes(AUTH_SCHEME,
                        new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().password(
                            new OAuthFlow().tokenUrl("/swagger-auth")))))
                .addSecurityItem(new SecurityRequirement().addList(AUTH_SCHEME));
    }
}
