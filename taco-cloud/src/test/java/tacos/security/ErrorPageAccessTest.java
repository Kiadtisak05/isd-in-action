package tacos.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Runs against a real server, because MockMvc does not forward to /error.
 * A missing public file must give an anonymous visitor a 404, not a redirect to /login.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ErrorPageAccessTest {

  @LocalServerPort
  private int port;

  private final HttpClient client = HttpClient.newHttpClient(); // does not follow redirects

  @Test
  public void missingPublicFile_ReturnsNotFound_ForAnonymousUser() throws Exception {
    assertThat(statusOf("/favicon.ico", "image/avif,image/webp,image/*,*/*;q=0.8")).isEqualTo(404);
    assertThat(statusOf("/images/no-such-image.png", "image/*")).isEqualTo(404);
  }

  @Test
  public void protectedPage_StillRedirectsToLogin() throws Exception {
    assertThat(statusOf("/design", "text/html")).isEqualTo(302);
  }

  private int statusOf(String path, String accept) throws Exception {
    HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
        .header("Accept", accept)
        .GET()
        .build();
    return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
  }
}
