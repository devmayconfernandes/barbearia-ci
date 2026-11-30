package com.trabalho.barbershop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.trabalho.barbershop.dto.ServicoRequestDTO;
import com.trabalho.barbershop.dto.ServicoResponseDTO;
import com.trabalho.barbershop.models.Servico;
import com.trabalho.barbershop.repositories.ServicoRepository;
import com.trabalho.barbershop.services.ServicoService;
import com.trabalho.barbershop.services.exceptions.DatabaseException;

// Testes de busca, listagem, atualização e exclusão de serviços
@ExtendWith(MockitoExtension.class)
class ServicoServiceCrudTest {

    @Mock
    private ServicoRepository repository;

    @InjectMocks
    private ServicoService service;

    private Servico servico(Long id, String nome, double preco) {
        Servico s = new Servico(nome, "descrição", preco, 30);
        s.setId(id);
        return s;
    }

    @Test
    void deveBuscarServicoPorIdComSucesso() { // caminho feliz

        // ARRANGE
        when(repository.findById(1L)).thenReturn(Optional.of(servico(1L, "Barba", 25.0)));

        // ACT
        ServicoResponseDTO response = service.buscarPorId(1L);

        // ASSERT
        assertThat(response.getNome()).isEqualTo("Barba");
        assertThat(response.getPreco()).isEqualTo(25.0);
    }

    @Test
    void deveLancarErroAoBuscarServicoInexistente() { // erro: ID não existe

        // ARRANGE
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // ACT + ASSERT
        DatabaseException ex = assertThrows(DatabaseException.class, () -> service.buscarPorId(99L));
        assertThat(ex.getMessage()).isEqualTo("Serviço não encontrado com id: 99");
    }

    @Test
    void deveListarTodosOsServicos() { // caminho feliz: listagem

        // ARRANGE
        when(repository.findAll()).thenReturn(List.of(
                servico(1L, "Corte", 40.0),
                servico(2L, "Barba", 25.0)));

        // ACT
        List<ServicoResponseDTO> lista = service.listarTodos();

        // ASSERT
        assertThat(lista).hasSize(2);
        assertThat(lista).extracting(ServicoResponseDTO::getNome).containsExactly("Corte", "Barba");
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHaServicos() { // borda: nada cadastrado

        // ARRANGE
        when(repository.findAll()).thenReturn(List.of());

        // ACT + ASSERT
        assertThat(service.listarTodos()).isEmpty();
    }

    @Test
    void deveAtualizarServicoComSucesso() { // caminho feliz: atualização

        // ARRANGE
        Servico existente = servico(1L, "Corte", 40.0);

        ServicoRequestDTO dto = new ServicoRequestDTO();
        dto.setNome("Corte"); // mesmo nome: não precisa checar duplicidade
        dto.setDescricao("Corte com degradê");
        dto.setPreco(50.0);
        dto.setDuracao(45);

        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Servico.class))).thenAnswer(inv -> inv.getArgument(0)); // devolve o próprio objeto salvo

        // ACT
        ServicoResponseDTO response = service.atualizar(1L, dto);

        // ASSERT
        assertThat(response.getPreco()).isEqualTo(50.0);
        assertThat(response.getDuracao()).isEqualTo(45);
    }

    @Test
    void deveLancarErroAoAtualizarParaNomeJaExistente() { // erro: renomear para nome de outro serviço

        // ARRANGE
        ServicoRequestDTO dto = new ServicoRequestDTO();
        dto.setNome("Barba");

        when(repository.findById(1L)).thenReturn(Optional.of(servico(1L, "Corte", 40.0)));
        when(repository.findByNome("Barba")).thenReturn(Optional.of(servico(2L, "Barba", 25.0)));

        // ACT + ASSERT
        assertThrows(DatabaseException.class, () -> service.atualizar(1L, dto));
        verify(repository, never()).save(any(Servico.class)); // não pode salvar nada
    }

    @Test
    void deveDeletarServicoExistente() { // caminho feliz: exclusão

        // ARRANGE
        when(repository.findById(1L)).thenReturn(Optional.of(servico(1L, "Corte", 40.0)));

        // ACT
        service.deletar(1L);

        // ASSERT
        verify(repository).deleteById(1L); // confirma que a exclusão foi chamada
    }

    @Test
    void naoDeveDeletarServicoInexistente() { // erro: excluir ID que não existe

        // ARRANGE
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // ACT + ASSERT
        assertThrows(DatabaseException.class, () -> service.deletar(99L));
        verify(repository, never()).deleteById(any());
    }
}
