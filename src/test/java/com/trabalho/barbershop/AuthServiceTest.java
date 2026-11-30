package com.trabalho.barbershop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.trabalho.barbershop.dto.AuthRequestDTO;
import com.trabalho.barbershop.dto.AuthResponseDTO;
import com.trabalho.barbershop.models.Usuario;
import com.trabalho.barbershop.repositories.UsuarioRepository;
import com.trabalho.barbershop.services.AuthService;
import com.trabalho.barbershop.services.exceptions.DatabaseException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository repository;

    @InjectMocks
    private AuthService service;

    private Usuario usuarioComSenha(String senhaPura) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Rafael");
        usuario.setEmail("rafael@gmail.com");
        usuario.setSenha(new BCryptPasswordEncoder().encode(senhaPura)); // senha guardada como hash
        return usuario;
    }

    @Test
    void deveFazerLoginComCredenciaisCorretas() { // caminho feliz

        // ARRANGE
        AuthRequestDTO dto = new AuthRequestDTO();
        dto.setEmail("rafael@gmail.com");
        dto.setSenha("123456");

        when(repository.findByEmail("rafael@gmail.com")).thenReturn(Optional.of(usuarioComSenha("123456")));

        // ACT
        AuthResponseDTO response = service.login(dto);

        // ASSERT
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("token-1");
    }

    @Test
    void deveLancarErroQuandoSenhaIncorreta() { // erro: senha errada

        // ARRANGE
        AuthRequestDTO dto = new AuthRequestDTO();
        dto.setEmail("rafael@gmail.com");
        dto.setSenha("senhaErrada");

        when(repository.findByEmail("rafael@gmail.com")).thenReturn(Optional.of(usuarioComSenha("123456")));

        // ACT + ASSERT
        DatabaseException ex = assertThrows(DatabaseException.class, () -> service.login(dto));
        assertThat(ex.getMessage()).isEqualTo("E-mail ou senha inválidos");
    }

    @Test
    void deveLancarErroQuandoEmailNaoCadastrado() { // erro: usuário inexistente

        // ARRANGE
        AuthRequestDTO dto = new AuthRequestDTO();
        dto.setEmail("naoexiste@gmail.com");
        dto.setSenha("123456");

        when(repository.findByEmail("naoexiste@gmail.com")).thenReturn(Optional.empty());

        // ACT + ASSERT
        assertThrows(DatabaseException.class, () -> service.login(dto));
    }
}
