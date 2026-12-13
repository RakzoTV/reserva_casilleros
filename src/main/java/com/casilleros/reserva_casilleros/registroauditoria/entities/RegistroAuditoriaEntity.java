package com.casilleros.reserva_casilleros.registroauditoria.entities;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "registro_auditoria")
public class RegistroAuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idRegistroAuditoria;

    @Column(nullable = false, length = 60)
    private String accion;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;

    @Column(length = 255)
    private String motivo;

    @Column(nullable = false, length = 60)
    private String entidad;

    @Column(nullable = false)
    private Long entidadId;

    // Vacio si lo hizo el temporizador
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    private UsuarioEntity usuario;
}
