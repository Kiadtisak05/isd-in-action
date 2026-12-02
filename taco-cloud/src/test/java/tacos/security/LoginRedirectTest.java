package tacos.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Where does the user land after logging in?
 *
 * Only a real page the user tried to open should be remembered. Requests the
 * browser makes in the background (favicon, icons, AJAX/JSON) must not be,
 * otherwise the user is sent to e.g. /favicon.ico after login and sees a 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class LoginRedirectTest {

  @Autowired
  private MockMvc mockMvc;

  private MockHttpSession session;

  @BeforeEach
  public void registerUser() throws Exception {
    mockMvc.perform(post("/register")
            .with(csrf())
            .param("username", "bob")
            .param("password", "secret123"))
        .andExpect(redirectedUrl("/login"));
    session = new MockHttpSession();
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "/favicon.ico",
      "/apple-touch-icon.png",
      "/.well-known/appspecific/com.chrome.devtools.json" })
  public void backgroundBrowserRequest_IsNotUsedAsLoginTarget(String path) throws Exception {
    // the Accept header Chrome sends when it fetches an icon by itself
    mockMvc.perform(get(path).session(session)
        .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8"));

    login().andExpect(redirectedUrl("/design"));
  }

  @Test
  public void jsonRequest_IsNotUsedAsLoginTarget() throws Exception {
    mockMvc.perform(get("/orders/current").session(session)
        .accept(MediaType.APPLICATION_JSON));

    login().andExpect(redirectedUrl("/design"));
  }

  @Test
  public void protectedPage_IsUsedAsLoginTarget_WithoutContinueParam() throws Exception {
    mockMvc.perform(get("/cart").session(session).accept(MediaType.TEXT_HTML))
        .andExpect(status().is3xxRedirection());

    login().andExpect(redirectedUrl("http://localhost/cart"));
  }

  private ResultActions login() throws Exception {
    return mockMvc.perform(post("/login")
            .session(session)
            .with(csrf())
            .param("username", "bob")
            .param("password", "secret123"))
        .andExpect(status().is3xxRedirection());
  }
}
