package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoAdmin;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroAdmin;
import com.barbersync.barbersync_api.exception.UsuarioNotFoundException;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Admin;
import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.Status;
import com.barbersync.barbersync_api.repository.AdminRepository;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdminService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Transactional
    public Admin cadastrarUsuarioAdmin(@Valid DadosCadastroAdmin dados) throws Exception {
        try {
            Usuario usuario = new Usuario();
            usuario.setNome(dados.nome());
            usuario.setEmail(dados.email());
            usuario.setSenha(passwordEncoder.encode(dados.senha()));

            Admin admin = new Admin();
            admin.setUsuario(usuario);
            admin.setAdminKey(dados.adminKey());
            admin.setStatus(Status.ATIVO);

            usuariosRepository.save(usuario);
            adminRepository.save(admin);

            UUID barbeariaId = BarbeariaContext.getBarbeariaId();

            BarberSyncAdmin bsAdmin = new BarberSyncAdmin();
            bsAdmin.setUsuario(usuario);
            bsAdmin.setBsRole(barbeariaId == null ? BsRole.ADMIN : BsRole.USER);
            barberSyncAdminRepository.save(bsAdmin);

            if (barbeariaId != null) {
                var barbearia = barbeariaRepository.findById(barbeariaId)
                        .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));
                BarbeariaUsuario vinculo = new BarbeariaUsuario();
                vinculo.setBarbearia(barbearia);
                vinculo.setUsuario(usuario);
                vinculo.setRole(Roles.ADMIN);
                vinculo.setAtivo(true);
                barbeariaUsuarioRepository.save(vinculo);
            }

            return admin;
        } catch (Exception e) {
            throw new Exception("Dados faltantes ou incorretos: " + e.getMessage());
        }
    }

    @Transactional
    public void alterarUsuarioAdmin(@Valid DadosAlteracaoAdmin dados) throws Exception {
        try {
            var admin = adminRepository.findById(dados.id()).orElseThrow(() -> new UsuarioNotFoundException("Admin não identificado no sistema"));

            var usuario = usuariosRepository.getReferenceById(admin.getUsuario().getId());

            if (dados.nome() != null) {
                usuario.setNome(dados.nome());
            }

            if (dados.email() != null) {
                usuario.setEmail(dados.email());
            }

            if (dados.senha() != null) {
                usuario.setSenha(passwordEncoder.encode(dados.senha()));
            }

            if (dados.adminKey() != null) {
                admin.setAdminKey(dados.adminKey());
            }
        } catch (Exception e) {
            throw new Exception("Erro em alteração de admin - Dados faltantes ou incorretos: " + e.getMessage());
        }
    }

    @Transactional
    public void desativarAdmin(Long id) throws Exception {
        try {
            if (adminRepository.countAllByAtivo() > 0) {
                var admin = adminRepository.findById(id).orElseThrow(() -> new UsuarioNotFoundException("Admin não identificado no sistema"));

                admin.setStatus(Status.DESATIVO);
            } else {
                throw new ValidacaoException("Impossível realizar exclusão: Deve haver no mínimo 1 ADMIN remanescente no sistema");
            }
        } catch (Exception e) {
            throw new Exception(e.getMessage());
        }
    }

    public boolean validarKey(@Valid String adminKey) {
        var admin = adminRepository.findByAdminKey(adminKey);
        return admin != null;
    }
}
