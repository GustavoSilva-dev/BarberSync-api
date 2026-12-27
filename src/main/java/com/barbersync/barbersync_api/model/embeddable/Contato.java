package com.barbersync.barbersync_api.model.embeddable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Contato {

    @Column(name = "telefone")
    private String telefone;

    @Column(name = "email_contato")
    private String emailContato;
}
