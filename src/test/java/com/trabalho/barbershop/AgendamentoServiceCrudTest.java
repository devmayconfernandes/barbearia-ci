package com.trabalho.barbershop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.trabalho.barbershop.dto.AgendamentoRequestDTO;
import com.trabalho.barbershop.dto.AgendamentoResponseDTO;
import com.trabalho.barbershop.models.Agendamento;
import com.trabalho.barbershop.models.Usuario;
import com.trabalho.barbershop.repositories.AgendamentoRepository;
import com.trabalho.barbershop.repositories.ServicoRepository;
import com.trabalho.barbershop.repositories.UsuarioRepository;
import com.trabalho.barbershop.services.AgendamentoService;
import com.trabalho.barbershop.services.exceptions.DatabaseException;

// Testes de busca, atualização e cancelamento de agendamentos
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceCrudTest {

    @Mock
    private AgendamentoRepository agendamentoRepository;
    @Mock
    private UsuarioRepository barbeiroRepository;
    @Mock
    private ServicoRepository servicoRepository;
    @InjectMocks
    private AgendamentoService service;

    private Agendamento agendamento(Long id, String telefone, String horario) {
        Agendamento a = new Agendamento();
        a.setId(id);
        a.setNomeCliente("João");
        a.setTelefoneCliente(telefone);
        a.setData("2026-05-20");
        a.setHorario(horario);
        return a;
    }

    @Test
    void deveBuscarAgendamentosPeloTelefoneDoCliente() { // caminho feliz: cliente consulta seus horários

        // ARRANGE
        when(agendamentoRepository.findByTelefoneCliente("43999999999")).thenReturn(List.of(
                agendamento(1L, "43999999999", "09:00"),
                agendamento(2L, "43999999999", "15:00")));

        // ACT
        List<AgendamentoResponseDTO> lista = service.buscarPorTelefone("43999999999");

        // ASSERT
        assertThat(lista).hasSize(2);
        assertThat(lista).extracting(AgendamentoResponseDTO::getHorario).containsExactly("09:00", "15:00");
    }

    @Test
    void deveRetornarListaVaziaParaTelefoneSemAgendamentos() { // borda: telefone sem nada marcado

        // ARRANGE
        when(agendamentoRepository.findByTelefoneCliente("43000000000")).thenReturn(Collections.emptyList());

        // ACT + ASSERT
        assertThat(service.buscarPorTelefone("43000000000")).isEmpty();
    }

    @Test
    void deveLancarErroAoBuscarAgendamentoInexistente() { // erro: ID não existe

        // ARRANGE
        when(agendamentoRepository.findById(50L)).thenReturn(Optional.empty());

        // ACT + ASSERT
        DatabaseException ex = assertThrows(DatabaseException.class, () -> service.buscarPorId(50L));
        assertThat(ex.getMessage()).isEqualTo("Agendamento não encontrado com id: 50");
    }

    @Test
    void deveCancelarAgendamentoExistente() { // caminho feliz: cancelamento

        // ARRANGE
        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento(1L, "43999999999", "10:00")));

        // ACT
        service.deletar(1L);

        // ASSERT
        verify(agendamentoRepository).deleteById(1L);
    }

    @Test
    void naoDeveCancelarAgendamentoInexistente() { // erro: cancelar ID que não existe

        // ARRANGE
        when(agendamentoRepository.findById(99L)).thenReturn(Optional.empty());

        // ACT + ASSERT
        assertThrows(DatabaseException.class, () -> service.deletar(99L));
        verify(agendamentoRepository, never()).deleteById(any());
    }

    @Test
    void deveLancarErroAoRemarcarParaHorarioOcupado() { // regra: não pode remarcar em cima de outro cliente

        // ARRANGE
        Usuario barbeiro = new Usuario();
        barbeiro.setId(1L);

        AgendamentoRequestDTO dto = new AgendamentoRequestDTO();
        dto.setBarbeiroId(1L);
        dto.setData("2026-05-20");
        dto.setHorario("16:00");
        dto.setServicosIds(Collections.singletonList(1L));

        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento(1L, "43999999999", "10:00")));
        when(barbeiroRepository.findById(1L)).thenReturn(Optional.of(barbeiro));
        when(servicoRepository.findAllById(any())).thenReturn(Collections.emptyList());
        when(agendamentoRepository.existsByUsuarioAndDataAndHorarioAndIdNot(barbeiro, "2026-05-20", "16:00", 1L))
                .thenReturn(true);

        // ACT + ASSERT
        DatabaseException ex = assertThrows(DatabaseException.class, () -> service.atualizar(1L, dto));
        assertThat(ex.getMessage()).isEqualTo("Este horário já está ocupado");
        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    @Test
    void deveRemarcarAgendamentoParaHorarioLivre() { // caminho feliz: remarcação

        // ARRANGE
        Usuario barbeiro = new Usuario();
        barbeiro.setId(1L);
        barbeiro.setNome("Rafael");

        AgendamentoRequestDTO dto = new AgendamentoRequestDTO();
        dto.setNomeCliente("João");
        dto.setTelefoneCliente("43999999999");
        dto.setBarbeiroId(1L);
        dto.setData("2026-05-20");
        dto.setHorario("17:00");
        dto.setServicosIds(Collections.singletonList(1L));

        when(agendamentoRepository.findById(1L)).thenReturn(Optional.of(agendamento(1L, "43999999999", "10:00")));
        when(barbeiroRepository.findById(1L)).thenReturn(Optional.of(barbeiro));
        when(servicoRepository.findAllById(any())).thenReturn(Collections.emptyList());
        when(agendamentoRepository.existsByUsuarioAndDataAndHorarioAndIdNot(barbeiro, "2026-05-20", "17:00", 1L))
                .thenReturn(false);
        when(agendamentoRepository.save(any(Agendamento.class))).thenAnswer(inv -> inv.getArgument(0));

        // ACT
        AgendamentoResponseDTO response = service.atualizar(1L, dto);

        // ASSERT
        assertThat(response.getHorario()).isEqualTo("17:00");
        assertThat(response.getUsuario().getNome()).isEqualTo("Rafael");
    }
}
