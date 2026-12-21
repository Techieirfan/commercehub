package com.commercehub.auth;

import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/signup") @ResponseStatus(HttpStatus.CREATED)
    public AuthService.Profile signup(@Valid @RequestBody AuthService.Signup body){return auth.signup(body);}
    @PostMapping("/login")
    public AuthService.Token login(@Valid @RequestBody AuthService.Login body){return auth.login(body);}
    @GetMapping("/me")
    public AuthService.Profile me(Principal user){return auth.profile(user.getName());}
    @PatchMapping("/me")
    public AuthService.Profile updateMe(Principal user, @Valid @RequestBody AuthService.ProfileUpdate body) {
        return auth.updateProfile(user.getName(), body);
    }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String h){auth.logout(h.substring(7));}
}
