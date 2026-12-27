package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.BarbeariaHorario;
import com.barbersync.barbersync_api.repository.BarbeariaHorarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Component
public class ValidadorHorarioFuncionamento implements ValidadorAgendamento {

    private final LocalTime horarioInicioFuncionamento = LocalTime.of(8, 0);
    private final LocalTime horarioFinalFuncionamento = LocalTime.of(21, 0);

    @Autowired
    private ServicoRepository servicoRepository;

    @Autowired
    private BarbeariaHorarioRepository barbeariaHorarioRepository;

    @Override
    public void validarAgendamento(DadosCadastroAgendamento dados) {
        var servico = servicoRepository.getReferenceById(dados.servicoId());
        LocalDateTime dataFinal = dados.dataHoraInicio().plusMinutes(servico.getDuracaoEmMinutos());

        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        if (barbeariaId == null && servico.getBarbearia() != null) {
            barbeariaId = servico.getBarbearia().getId();
        }

        if (barbeariaId != null) {
            List<BarbeariaHorario> horariosDaBarbearia = barbeariaHorarioRepository.findByBarbeariaId(barbeariaId);
            if (!horariosDaBarbearia.isEmpty()) {
                DayOfWeek diaSemana = dados.dataHoraInicio().getDayOfWeek();
                BarbeariaHorario horarioDoDia = horariosDaBarbearia.stream()
                        .filter(h -> h.getDiaSemana() == diaSemana)
                        .findFirst()
                        .orElseThrow(() -> new ValidacaoException("HORÁRIO INVÁLIDO: A barbearia não funciona neste dia da semana."));

                if (Boolean.TRUE.equals(horarioDoDia.getFechado())
                        || horarioDoDia.getHoraAbertura() == null
                        || horarioDoDia.getHoraFechamento() == null) {
                    throw new ValidacaoException("HORÁRIO INVÁLIDO: A barbearia está fechada neste dia da semana.");
                }

                boolean cruzaDia = dataFinal.toLocalDate().isAfter(dados.dataHoraInicio().toLocalDate());
                boolean horarioInicioInvalido = dados.dataHoraInicio().toLocalTime().isBefore(horarioDoDia.getHoraAbertura());
                boolean horarioFinalInvalido = dataFinal.toLocalTime().isAfter(horarioDoDia.getHoraFechamento());

                if (cruzaDia || horarioInicioInvalido || horarioFinalInvalido) {
                    throw new ValidacaoException("HORÁRIO INVÁLIDO: A barbearia funciona entre "
                            + horarioDoDia.getHoraAbertura() + " e " + horarioDoDia.getHoraFechamento() + " neste dia.");
                }
                return;
            }
        }

        boolean horarioInicioInvalido = dados.dataHoraInicio().toLocalTime().isBefore(horarioInicioFuncionamento);
        boolean horarioFinalInvalido = dataFinal.toLocalTime().isAfter(horarioFinalFuncionamento);
        boolean diaInvalido = dados.dataHoraInicio().getDayOfWeek() == DayOfWeek.SUNDAY;

        if (horarioInicioInvalido || horarioFinalInvalido || diaInvalido) {
            throw new ValidacaoException("HORÁRIO INVÁLIDO: A barbearia só funciona entre 08:00 e 21:00, de segunda à sábado.");
        }
    }
}
