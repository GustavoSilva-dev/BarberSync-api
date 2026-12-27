package com.barbersync.barbersync_api.security;

import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService implements UserDetailsService {

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var usuario = usuariosRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + email));

        BsRole bsRole = barberSyncAdminRepository.findByUsuarioId(usuario.getId())
                .map(BarberSyncAdmin::getBsRole)
                .orElse(BsRole.USER);

        return new UsuarioAutenticado(usuario, bsRole, null, null);
    }
}
