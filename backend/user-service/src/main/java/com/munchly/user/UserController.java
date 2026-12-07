package com.munchly.user;

import com.munchly.user.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** The gateway validates the JWT and passes the caller's id in the X-User-Id header. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserRepository users;
    private final AddressRepository addresses;

    public UserController(UserRepository users, AddressRepository addresses) {
        this.users = users;
        this.addresses = addresses;
    }

    @GetMapping
    public UserView me(@RequestHeader("X-User-Id") Long userId) {
        return users.findById(userId).map(UserView::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
    }

    @GetMapping("/addresses")
    public List<Address> list(@RequestHeader("X-User-Id") Long userId) {
        return addresses.findByUserIdOrderByIdDesc(userId);
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public Address add(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody AddressRequest req) {
        Address a = new Address();
        a.setUserId(userId);
        a.setLabel(req.label());
        a.setLine1(req.line1());
        a.setArea(req.area());
        a.setCity(req.city());
        a.setPincode(req.pincode());
        return addresses.save(a);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        Address a = addresses.findById(id)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        addresses.delete(a);
    }
}
