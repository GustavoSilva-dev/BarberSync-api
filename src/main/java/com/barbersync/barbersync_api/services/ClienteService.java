package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoCliente;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroCliente;
import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Cliente;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.Status;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ClienteRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
public class ClienteService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Transactional
    public Cliente cadastrarUsuarioCliente(DadosCadastroCliente dados) throws Exception {
        try {
            Usuario usuario = new Usuario();

            usuario.setNome(dados.nome());
            usuario.setEmail(dados.email());
            usuario.setSenha(passwordEncoder.encode(dados.senha()));

            Cliente cliente = new Cliente();

            if (Objects.equals(dados.telefone(), "")) {
                cliente.setTelefone("");
            } else {
                cliente.setTelefone(dados.telefone());
            }
            cliente.setStatus(Status.ATIVO);
            cliente.setUsuario(usuario);

            usuariosRepository.save(usuario);
            clienteRepository.save(cliente);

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

            return cliente;
        } catch (Exception e) {
            throw new Exception("Dados faltantes ou incorretos: " + e.getMessage());
        }
    }

    @Transactional
    public Cliente alterarUsuarioCliente(@Valid DadosAlteracaoCliente dados) throws Exception {
        try {
            var cliente = clienteRepository.findById(dados.id()).orElseThrow(() -> new UsernameNotFoundException("Cliente não encontrado"));
            var usuario = usuariosRepository.getReferenceById(cliente.getUsuario().getId());

            if (dados.nome() != null) {
                usuario.setNome(dados.nome());
            }

            if (dados.email() != null) {
                usuario.setEmail(dados.email());
            }

            if (dados.senha() != null) {
                usuario.setSenha(passwordEncoder.encode(dados.senha()));
            }

            if (dados.telefone() != null) {
                cliente.setTelefone(dados.telefone());
            }

            usuariosRepository.save(usuario);
            clienteRepository.save(cliente);
            return cliente;
        } catch (Exception e) {
            throw new Exception("Dados incorretos - não foi possível alterar o usuário: " + e.getMessage());
        }
    }

    @Transactional
    public void deletarUsuarioCliente(Long id) {
        var cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Cliente não encontrado"));

        cliente.setStatus(Status.DESATIVO);

        clienteRepository.save(cliente);
    }
}
