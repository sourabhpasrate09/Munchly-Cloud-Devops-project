package com.munchly.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {
    }

    public record RegisterRequest(@NotBlank String name,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min = 6, max = 72) String password,
                                  String phone) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record UserView(Long id, String name, String email, String phone) {
        static UserView of(User u) {
            return new UserView(u.getId(), u.getName(), u.getEmail(), u.getPhone());
        }
    }

    public record AuthResponse(String token, UserView user) {
    }

    public record AddressRequest(@NotBlank String label, @NotBlank String line1, @NotBlank String area,
                                 @NotBlank String city, @NotBlank String pincode) {
    }
}
