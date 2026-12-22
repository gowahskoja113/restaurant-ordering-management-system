package com.roms.backend.auth.security;

import com.roms.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public StaffPrincipal loadUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(StaffPrincipal::from)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
