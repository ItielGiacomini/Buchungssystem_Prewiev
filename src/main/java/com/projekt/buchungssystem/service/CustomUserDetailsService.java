package com.projekt.buchungssystem.service;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.repository.BenutzerRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final BenutzerRepository benutzerRepository;

    public CustomUserDetailsService(BenutzerRepository benutzerRepository) {
        this.benutzerRepository = benutzerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Benutzer benutzer = benutzerRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Benutzer nicht gefunden: " + email));

        return new User(
            benutzer.getEmail(),
            benutzer.getPasswortHash(),
            benutzer.getAktiv(),
            true, true, true,
            List.of(new SimpleGrantedAuthority("ROLE_" + benutzer.getRolle().getName()))
        );
    }
}
