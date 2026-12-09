package tacos.security;

import jakarta.validation.Valid;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import tacos.data.UserRepository;

@Controller
@RequestMapping("/register")
public class RegistrationController {

  private final UserRepository userRepo;
  private final PasswordEncoder passwordEncoder;

  public RegistrationController(
      UserRepository userRepo, PasswordEncoder passwordEncoder) {
    this.userRepo = userRepo;
    this.passwordEncoder = passwordEncoder;
  }

  @GetMapping
  public String registerForm(Model model) {
    model.addAttribute("registrationForm", new RegistrationForm());
    return "registration";
  }

  @PostMapping
  public String processRegistration(
      @Valid RegistrationForm form, Errors errors) {

    if (form.getConfirm() != null && !form.getConfirm().equals(form.getPassword())) {
      errors.rejectValue("confirm", "mismatch", "Passwords do not match");
    }
    if (form.getUsername() != null && userRepo.findByUsername(form.getUsername()) != null) {
      errors.rejectValue("username", "taken", "Username is already taken");
    }
    if (errors.hasErrors()) {
      return "registration";
    }

    userRepo.save(form.toUser(passwordEncoder));
    return "redirect:/login";
  }

}
