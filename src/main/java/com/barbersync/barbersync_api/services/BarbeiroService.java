package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoBarbeiro;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroBarbeiro;
import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Barbeiro;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.Status;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.BarbeiroRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BarbeiroService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarbeiroRepository barbeiroRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Transactional
    public Barbeiro cadastrarUsuarioBarbeiro(@Valid DadosCadastroBarbeiro dados) throws Exception {
        try {
            Usuario usuario = new Usuario();
            usuario.setNome(dados.nome());
            usuario.setEmail(dados.email());
            usuario.setSenha(passwordEncoder.encode(dados.senha()));

            Barbeiro barbeiro = new Barbeiro();
            barbeiro.setCpf(dados.cpf());
            barbeiro.setTelefone(dados.telefone());
            barbeiro.setUsuario(usuario);
            barbeiro.setStatus(Status.ATIVO);

            usuariosRepository.save(usuario);
            barbeiroRepository.save(barbeiro);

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
                vinculo.setRole(Roles.BARBEIRO);
                vinculo.setAtivo(true);
                barbeariaUsuarioRepository.save(vinculo);
            }

            return barbeiro;
        } catch (Exception e) {
            throw new Exception("Dados faltantes ou incorretos: " + e.getMessage());
        }
    }

    @Transactional
    public Barbeiro mudarBarbeiro(@Valid DadosAlteracaoBarbeiro dados) throws Exception {
        try {
            var barbeiro = barbeiroRepository.findById(dados.id()).orElseThrow(() -> new UsernameNotFoundException("Barbeiro não encontrado"));

            var usuario = usuariosRepository.getReferenceById(barbeiro.getUsuario().getId());

            if (dados.nome() != null) {
                usuario.setNome(dados.nome());
            }

            if (dados.email() != null) {
                usuario.setEmail(dados.email());
            }

            if (dados.telefone() != null) {
                barbeiro.setTelefone(dados.telefone());
            }

            if (dados.cpf() != null) {
                barbeiro.setCpf(dados.cpf());
            }

            barbeiroRepository.save(barbeiro);
            usuariosRepository.save(usuario);
            return barbeiro;
        } catch (Exception e) {
            throw new Exception("Dados incorretos - Não foi possível alterar o usuário: " + e.getMessage());
        }
    }

    @Transactional
    public void desativarBarbeiro(Long id) {
        var barbeiro = barbeiroRepository.findById(id).orElseThrow(() -> new UsernameNotFoundException("Barbeiro não encontrado"));

        barbeiro.setStatus(Status.DESATIVO);
        barbeiroRepository.save(barbeiro);
    }
}
