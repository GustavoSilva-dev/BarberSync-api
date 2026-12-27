package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.servico.DadosAlterarServico;
import com.barbersync.barbersync_api.dto.servico.DadosCadastroServico;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ServicoService {

    @Autowired
    private ServicoRepository servicoRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    public Page<Servico> listarServicosAtivosPorBarbearia(UUID barbeariaId, Pageable paginacao) {
        if (!barbeariaRepository.existsById(barbeariaId)) {
            throw new EntityNotFoundException("Barbearia não encontrada.");
        }
        return servicoRepository.findAllByBarbeariaIdAndAtivoTrue(barbeariaId, paginacao);
    }

    @Transactional
    public Servico cadastrarServico(UUID barbeariaId, @Valid DadosCadastroServico dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoServicos(barbeariaId, usuarioAutenticado);

        Barbearia barbearia = barbeariaRepository.findById(barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));

        var servico = new Servico();
        servico.setNome(dados.nome());
        servico.setDescricao(dados.descricao());
        servico.setPreco(dados.preco());
        servico.setDuracaoEmMinutos(dados.duracaoEmMinutos());
        servico.setAtivo(true);
        servico.setBarbearia(barbearia);

        return servicoRepository.save(servico);
    }

    @Transactional
    public Servico alterarServico(UUID barbeariaId, Long servicoId, @Valid DadosAlterarServico dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoServicos(barbeariaId, usuarioAutenticado);

        var servico = servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(servicoId, barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Serviço não encontrado para esta barbearia."));

        if (dados.nome() != null) {
            servico.setNome(dados.nome());
        }

        if (dados.descricao() != null) {
            servico.setDescricao(dados.descricao());
        }

        if (dados.preco() != null) {
            servico.setPreco(dados.preco());
        }

        if (dados.duracaoEmMinutos() != null) {
            servico.setDuracaoEmMinutos(dados.duracaoEmMinutos());
        }

        return servicoRepository.save(servico);
    }

    @Transactional
    public void excluirServico(UUID barbeariaId, Long servicoId, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoServicos(barbeariaId, usuarioAutenticado);

        var servico = servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(servicoId, barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Serviço não encontrado para esta barbearia."));

        servico.setAtivo(false);
        servicoRepository.save(servico);
    }

    private void validarAcessoGestaoServicos(UUID barbeariaId, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isBsAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> "BS_ADMIN".equals(a.getAuthority()));
            if (isBsAdmin) {
                return;
            }
            throw new AccessDeniedException("ACESSO NEGADO: Usuário não autenticado para gerenciar serviços desta barbearia.");
        }
        if (usuarioAutenticado.isBsAdmin()) {
            return;
        }
        boolean autorizadoNaBarbearia = barbeariaUsuarioRepository
                .findByBarbeariaIdAndUsuarioIdAndAtivoTrue(barbeariaId, usuarioAutenticado.getUsuarioId())
                .map(v -> v.getRole() == Roles.ADMIN || v.getRole() == Roles.BARBEIRO)
                .orElse(false);

        if (!autorizadoNaBarbearia) {
            throw new AccessDeniedException("ACESSO NEGADO: Você não tem permissão para gerenciar serviços desta barbearia.");
        }
    }
}
