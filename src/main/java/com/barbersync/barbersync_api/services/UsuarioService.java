package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.auth.DadosVinculoResumo;
import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoUsuario;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroUsuario;
import com.barbersync.barbersync_api.dto.usuario.DadosRetornoUsuario;
import com.barbersync.barbersync_api.exception.UsuarioNotFoundException;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UsuarioService {

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public DadosRetornoUsuario cadastrarUsuario(@Valid DadosCadastroUsuario dados) {
        if (usuariosRepository.existsByEmail(dados.email())) {
            throw new ValidacaoException("Já existe um usuário cadastrado com este e-mail.");
        }

        String cpfNormalizado = normalizarCampoOpcional(dados.cpf());
        if (cpfNormalizado != null && usuariosRepository.existsByCpf(cpfNormalizado)) {
            throw new ValidacaoException("Já existe um usuário cadastrado com este CPF.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(dados.nome());
        usuario.setEmail(dados.email());
        usuario.setSenha(passwordEncoder.encode(dados.senha()));
        usuario.setTelefone(normalizarCampoOpcional(dados.telefone()));
        usuario.setCpf(cpfNormalizado);
        usuariosRepository.save(usuario);

        BarberSyncAdmin bsAdmin = new BarberSyncAdmin();
        bsAdmin.setUsuario(usuario);
        bsAdmin.setBsRole(BsRole.USER);
        barberSyncAdminRepository.save(bsAdmin);

        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        if (barbeariaId != null) {
            var barbearia = barbeariaRepository.findById(barbeariaId)
                    .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));
            BarbeariaUsuario vinculo = new BarbeariaUsuario();
            vinculo.setBarbearia(barbearia);
            vinculo.setUsuario(usuario);
            vinculo.setRole(Roles.CLIENTE);
            vinculo.setAtivo(true);
            barbeariaUsuarioRepository.save(vinculo);
        }

        return montarRetorno(usuario);
    }

    public Page<DadosRetornoUsuario> listarUsuarios(Pageable pageable) {
        return usuariosRepository.findAll(pageable).map(this::montarRetorno);
    }

    public DadosRetornoUsuario obterUsuarioAutenticado(UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }
        Usuario usuario = usuariosRepository.findById(usuarioAutenticado.getUsuarioId())
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));
        return montarRetorno(usuario);
    }

    public DadosRetornoUsuario buscarPorId(Long id, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoAoProprioUsuarioOuBsAdmin(id, usuarioAutenticado);
        Usuario usuario = usuariosRepository.findById(id)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));
        return montarRetorno(usuario);
    }

    @Transactional
    public DadosRetornoUsuario alterarUsuario(Long id, @Valid DadosAlteracaoUsuario dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoAoProprioUsuarioOuBsAdmin(id, usuarioAutenticado);

        Usuario usuario = usuariosRepository.findById(id)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));

        if (dados.nome() != null && !dados.nome().isBlank()) {
            usuario.setNome(dados.nome());
        }

        if (dados.email() != null && !dados.email().isBlank() && !dados.email().equals(usuario.getEmail())) {
            if (usuariosRepository.existsByEmail(dados.email())) {
                throw new ValidacaoException("Já existe um usuário cadastrado com este e-mail.");
            }
            usuario.setEmail(dados.email());
        }

        if (dados.senha() != null && !dados.senha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(dados.senha()));
        }

        if (dados.telefone() != null) {
            usuario.setTelefone(normalizarCampoOpcional(dados.telefone()));
        }

        if (dados.cpf() != null) {
            String cpfNormalizado = normalizarCampoOpcional(dados.cpf());
            if (cpfNormalizado != null
                    && !cpfNormalizado.equals(usuario.getCpf())
                    && usuariosRepository.existsByCpf(cpfNormalizado)) {
                throw new ValidacaoException("Já existe um usuário cadastrado com este CPF.");
            }
            usuario.setCpf(cpfNormalizado);
        }

        usuariosRepository.save(usuario);
        return montarRetorno(usuario);
    }

    private String normalizarCampoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    @Transactional
    public void excluirUsuario(Long id) {
        Usuario usuario = usuariosRepository.findById(id)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuário não encontrado."));

        barberSyncAdminRepository.findByUsuarioId(id).ifPresent(barberSyncAdminRepository::delete);
        usuariosRepository.delete(usuario);
    }

    private DadosRetornoUsuario montarRetorno(Usuario usuario) {
        BsRole bsRole = barberSyncAdminRepository.findByUsuarioId(usuario.getId())
                .map(BarberSyncAdmin::getBsRole)
                .orElse(BsRole.USER);

        List<DadosVinculoResumo> barbearias = barbeariaUsuarioRepository.findByUsuarioIdAndAtivoTrue(usuario.getId())
                .stream()
                .map(DadosVinculoResumo::new)
                .toList();

        return new DadosRetornoUsuario(usuario, bsRole, barbearias);
    }

    private void validarAcessoAoProprioUsuarioOuBsAdmin(Long id, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }
        if (!usuarioAutenticado.isBsAdmin() && !usuarioAutenticado.getUsuarioId().equals(id)) {
            throw new AccessDeniedException("ACESSO NEGADO: Você só pode acessar ou alterar o seu próprio usuário.");
        }
    }
}
