package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.model.Cliente;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoCliente;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroCliente;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.Status;
import com.barbersync.barbersync_api.repository.ClienteRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class ClienteService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    public Cliente cadastrarUsuarioCliente(DadosCadastroCliente dados) throws Exception {
        try {
            Usuario usuario = new Usuario();

            usuario.setNome(dados.nome());
            usuario.setEmail(dados.email());
            usuario.setSenha(passwordEncoder.encode(dados.senha()));
            usuario.setRole(Roles.CLIENTE);

            Cliente cliente = new Cliente();

            if (Objects.equals(dados.telefone(), "")) {
                cliente.setTelefone("");
            } else {
                cliente.setTelefone(dados.telefone());
            }
            cliente.setUsuario(usuario);

            usuariosRepository.save(usuario);
            clienteRepository.save(cliente);

            return cliente;
        } catch (Exception e) {
            throw new Exception("Dados faltantes ou incorretos: " + e.getMessage());
        }
    }

    public Cliente alterarUsuarioCliente(@Valid DadosAlteracaoCliente dados) throws Exception {
        try {
            var cliente = clienteRepository.findById(dados.id()).orElseThrow(() -> new UsernameNotFoundException("Cliente não encontrado"));
            var usuario = usuariosRepository.getReferenceById(cliente.getUsuario().getId());

            if(dados.nome() != null){
                usuario.setNome(dados.nome());
            }

            if(dados.email() != null){
                usuario.setEmail(dados.email());
            }

            if(dados.senha() != null){
                usuario.setSenha(passwordEncoder.encode(dados.senha()));
            }

            if(dados.telefone() != null){
                cliente.setTelefone(dados.telefone());
            }

            usuariosRepository.save(usuario);
            clienteRepository.save(cliente);
            return cliente;
        } catch (Exception e) {
            throw new Exception("Dados incorretos - não foi possível alterar o usuário: " + e.getMessage());
        }
    }

    public void deletarUsuarioCliente(Long id) {
        var cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Barbeiro não encontrado"));

        cliente.setStatus(Status.DESATIVO);

        clienteRepository.save(cliente);
    }
}
