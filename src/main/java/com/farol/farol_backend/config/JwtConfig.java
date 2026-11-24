package com.farol.farol_backend.config;

import com.farol.farol_backend.repository.UsuarioRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
public class JwtConfig {
    @Value("${farol.jwt.secret}")
    private String secret;

    @Bean
    public SecretKey jwtSecretKey() {
        return new SecretKeySpec(Base64.getDecoder().decode(secret), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey secretKey, UsuarioRepository usuarioRepository) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> versaoSegurancaValidator = jwt -> {
            var usuario = usuarioRepository.findByEmailIgnoreCase(jwt.getSubject());
            Object claim = jwt.getClaims().get("ver");
            int versao = claim instanceof Number numero ? numero.intValue() : 0;
            if (usuario.isEmpty()) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token", "Usuário não encontrado.", null));
            }
            if (!usuario.get().isEmailVerificado()) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "email_unverified", "O e-mail da conta precisa ser confirmado.", null));
            }
            if (usuario.get().getVersaoSeguranca() != versao) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token", "A sessão foi invalidada.", null));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("farol"), versaoSegurancaValidator));
        return decoder;
    }
}
