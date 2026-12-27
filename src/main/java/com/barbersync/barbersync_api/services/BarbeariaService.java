package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.barbearia.DadosAlteracaoBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosAlteracaoVinculoBarbeariaUsuario;
import com.barbersync.barbersync_api.dto.barbearia.DadosCadastroBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosHorarioBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosVinculoBarbeariaUsuario;
import com.barbersync.barbersync_api.exception.UsuarioNotFoundException;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.BarbeariaHorario;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.embeddable.Contato;
import com.barbersync.barbersync_api.model.embeddable.Endereco;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.repository.BarbeariaHorarioRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class BarbeariaService {

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaHorarioRepository barbeariaHorarioRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Transactional
    public Barbearia cadastrarBarbearia(@Valid DadosCadastroBarbearia dados) {
        Barbearia barbearia = new Barbearia();
        barbearia.setNome(dados.nome());
        barbearia.setCnpj(dados.cnpj());
        barbearia.setLogoUrl(dados.logoUrl());
        barbearia.setContato(dados.contato() != null ? dados.contato().toEntity() : null);
        barbearia.setEndereco(dados.endereco() != null ? dados.endereco().toEntity() : null);
        barbearia.setTimezone(dados.timezone());
        barbearia.setTempoAntecedenciaCancelamento(dados.tempoAntecedenciaCancelamento());
        barbearia.setIntervaloSlotMin(dados.intervaloSlotMin());

        return barbeariaRepository.save(barbearia);
    }

    public Page<Barbearia> listarBarbearias(Pageable pageable) {
        return barbeariaRepository.findAll(pageable);
    }

    public Barbearia buscarPorId(UUID id) {
        return barbeariaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));
    }

    @Transactional
    public Barbearia alterarBarbearia(UUID id, @Valid DadosAlteracaoBarbearia dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(id, usuarioAutenticado);

        Barbearia barbearia = buscarPorId(id);

        if (dados.nome() != null && !dados.nome().isBlank()) {
            barbearia.setNome(dados.nome());
        }
        if (dados.cnpj() != null) {
            barbearia.setCnpj(dados.cnpj());
        }
        if (dados.logoUrl() != null) {
            barbearia.setLogoUrl(dados.logoUrl());
        }
        if (dados.contato() != null) {
            Contato contato = barbearia.getContato() != null ? barbearia.getContato() : new Contato();
            if (dados.contato().telefone() != null) {
                contato.setTelefone(dados.contato().telefone());
            }
            if (dados.contato().emailContato() != null) {
                contato.setEmailContato(dados.contato().emailContato());
            }
            barbearia.setContato(contato);
        }
        if (dados.endereco() != null) {
            Endereco endereco = barbearia.getEndereco() != null ? barbearia.getEndereco() : new Endereco();
            if (dados.endereco().cep() != null) {
                endereco.setCep(dados.endereco().cep());
            }
            if (dados.endereco().estado() != null) {
                endereco.setEstado(dados.endereco().estado());
            }
            barbearia.setEndereco(endereco);
        }
        if (dados.timezone() != null) {
            barbearia.setTimezone(dados.timezone());
        }
        if (dados.tempoAntecedenciaCancelamento() != null) {
            barbearia.setTempoAntecedenciaCancelamento(dados.tempoAntecedenciaCancelamento());
        }
        if (dados.intervaloSlotMin() != null) {
            barbearia.setIntervaloSlotMin(dados.intervaloSlotMin());
        }

        return barbeariaRepository.save(barbearia);
    }

    @Transactional
    public void excluirBarbearia(UUID id) {
        Barbearia barbearia = buscarPorId(id);
        barbeariaHorarioRepository.deleteByBarbeariaId(id);
        barbeariaRepository.delete(barbearia);
    }

    public List<BarbeariaHorario> listarHorarios(UUID barbeariaId) {
        buscarPorId(barbeariaId);
        return barbeariaHorarioRepository.findByBarbeariaId(barbeariaId);
    }

    @Transactional
    public List<BarbeariaHorario> configurarHorarios(UUID barbeariaId, List<@Valid DadosHorarioBarbearia> horarios, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(barbeariaId, usuarioAutenticado);
        Barbearia barbearia = buscarPorId(barbeariaId);

        if (horarios == null || horarios.isEmpty()) {
            throw new ValidacaoException("Informe ao menos um horário de funcionamento.");
        }

        for (DadosHorarioBarbearia item : horarios) {
            if (Boolean.FALSE.equals(item.fechado())) {
                if (item.horaAbertura() == null || item.horaFechamento() == null) {
                    throw new ValidacaoException("Horário de abertura e fechamento são obrigatórios para dias abertos (" + item.diaSemana() + ").");
                }
                if (!item.horaAbertura().isBefore(item.horaFechamento())) {
                    throw new ValidacaoException("Horário de abertura deve ser anterior ao horário de fechamento (" + item.diaSemana() + ").");
                }
            }

            BarbeariaHorario horario = barbeariaHorarioRepository
                    .findByBarbeariaIdAndDiaSemana(barbeariaId, item.diaSemana())
                    .orElseGet(BarbeariaHorario::new);

            horario.setBarbearia(barbearia);
            horario.setDiaSemana(item.diaSemana());
            horario.setFechado(item.fechado());
            horario.setHoraAbertura(Boolean.TRUE.equals(item.fechado()) ? null : item.horaAbertura());
            horario.setHoraFechamento(Boolean.TRUE.equals(item.fechado()) ? null : item.horaFechamento());

            barbeariaHorarioRepository.save(horario);
        }

        return barbeariaHorarioRepository.findByBarbeariaId(barbeariaId);
    }

    @Transactional
    public BarbeariaUsuario vincularUsuario(UUID barbeariaId, @Valid DadosVinculoBarbeariaUsuario dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(barbeariaId, usuarioAutenticado);
        Barbearia barbearia = buscarPorId(barbeariaId);

        var usuario = usuariosRepository.findById(dados.usuarioId())
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));

        var existente = barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbeariaId, dados.usuarioId());
        if (existente.isPresent()) {
            BarbeariaUsuario vinculo = existente.get();
            if (Boolean.TRUE.equals(vinculo.getAtivo())) {
                throw new ValidacaoException("Usuário já está vinculado a esta barbearia.");
            }
            vinculo.setRole(dados.role());
            vinculo.setAtivo(true);
            return barbeariaUsuarioRepository.save(vinculo);
        }

        BarbeariaUsuario vinculo = new BarbeariaUsuario();
        vinculo.setBarbearia(barbearia);
        vinculo.setUsuario(usuario);
        vinculo.setRole(dados.role());
        vinculo.setAtivo(true);

        return barbeariaUsuarioRepository.save(vinculo);
    }

    public Page<BarbeariaUsuario> listarUsuariosDaBarbearia(UUID barbeariaId, Pageable pageable, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(barbeariaId, usuarioAutenticado);
        buscarPorId(barbeariaId);
        return barbeariaUsuarioRepository.findByBarbeariaIdAndAtivoTrue(barbeariaId, pageable);
    }

    @Transactional
    public BarbeariaUsuario alterarVinculoUsuario(UUID barbeariaId, Long usuarioId, @Valid DadosAlteracaoVinculoBarbeariaUsuario dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(barbeariaId, usuarioAutenticado);

        BarbeariaUsuario vinculo = barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbeariaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Vínculo de usuário não encontrado nesta barbearia."));

        vinculo.setRole(dados.role());
        if (dados.ativo() != null) {
            vinculo.setAtivo(dados.ativo());
        }

        return barbeariaUsuarioRepository.save(vinculo);
    }

    @Transactional
    public void desativarVinculoUsuario(UUID barbeariaId, Long usuarioId, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoBarbearia(barbeariaId, usuarioAutenticado);

        BarbeariaUsuario vinculo = barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbeariaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Vínculo de usuário não encontrado nesta barbearia."));

        vinculo.setAtivo(false);
        barbeariaUsuarioRepository.save(vinculo);
    }

    public void validarAcessoGestaoBarbearia(UUID barbeariaId, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            boolean isBsAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> "BS_ADMIN".equals(a.getAuthority()));
            if (isBsAdmin) {
                return;
            }
            throw new AccessDeniedException("ACESSO NEGADO: Usuário não autenticado para gerenciar esta barbearia.");
        }
        if (usuarioAutenticado.isBsAdmin()) {
            return;
        }
        boolean isAdminDestaBarbearia = barbeariaUsuarioRepository
                .existsByBarbeariaIdAndUsuarioIdAndRoleAndAtivoTrue(barbeariaId, usuarioAutenticado.getUsuarioId(), Roles.ADMIN);

        if (!isAdminDestaBarbearia) {
            throw new AccessDeniedException("ACESSO NEGADO: Você não tem permissão para gerenciar esta barbearia.");
        }
    }
}
