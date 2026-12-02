import { DatePipe } from '@angular/common';
import {
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ROLES } from '../../../core/auth/roles';
import { SesionService } from '../../../core/auth/sesion.service';
import { ApiError } from '../../../core/models/api-error';
import { Usuario } from '../../usuarios/models/usuario';
import { UsuariosService } from '../../usuarios/services/usuarios';
import {
  EstadoReclamo,
  PrioridadReclamo,
  Reclamo,
  TipoSeguimiento,
} from '../models/reclamo';
import { ReclamosService } from '../services/reclamos';

@Component({
  selector: 'app-detalle-reclamo',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './detalle-reclamo.html',
  styleUrl: './detalle-reclamo.css',
})
export class DetalleReclamo implements OnInit {
  private readonly reclamosService = inject(ReclamosService);
  private readonly usuariosService = inject(UsuariosService);
  private readonly sesionService = inject(SesionService);

  readonly idExterno = input.required<string>();

  readonly reclamo = signal<Reclamo | null>(null);
  readonly responsables = signal<Usuario[]>([]);

  readonly cargando = signal(true);
  readonly operacion = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly errorAccion = signal<string | null>(null);
  readonly mensaje = signal<string | null>(null);

  readonly esAdmin = this.sesionService.tieneAlgunRol([
    ROLES.ADMIN,
  ]);

  readonly esRecepcionista =
    this.sesionService.tieneAlgunRol([
      ROLES.RECEPCIONISTA,
    ]);

  readonly esResponsable = computed(() => {
    const reclamo = this.reclamo();
    const idUsuario = this.sesionService.idUsuario();

    return (
      reclamo !== null
      && idUsuario !== null
      && reclamo.idResponsable === idUsuario
    );
  });

  readonly puedeTratar = computed(
    () => this.esAdmin || this.esResponsable()
  );

  readonly puedeAsignar = computed(() => {
    const reclamo = this.reclamo();

    return (
      this.esAdmin
      && reclamo !== null
      && reclamo.estado !== 'CERRADO'
    );
  });

  readonly puedeAgregarSeguimiento = computed(() => {
    const reclamo = this.reclamo();

    return (
      this.puedeTratar()
      && reclamo?.estado === 'EN_TRATAMIENTO'
    );
  });

  readonly estadosDisponibles = computed<EstadoReclamo[]>(() => {
    const reclamo = this.reclamo();

    if (reclamo === null) {
      return [];
    }

    const estados: EstadoReclamo[] = [];

    if (
      reclamo.estado === 'REGISTRADO'
      && reclamo.idResponsable
      && this.puedeTratar()
    ) {
      estados.push('EN_TRATAMIENTO');
    }

    if (
      reclamo.estado === 'EN_TRATAMIENTO'
      && this.puedeTratar()
    ) {
      estados.push('RESUELTO');
    }

    if (reclamo.estado === 'RESUELTO') {
      if (this.puedeTratar()) {
        estados.push('EN_TRATAMIENTO');
      }

      if (this.esAdmin || this.esRecepcionista) {
        estados.push('CERRADO');
      }
    }

    return estados;
  });

  readonly formularioAsignacion = new FormGroup({
    idResponsableExterno: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  readonly formularioPrioridad = new FormGroup({
    prioridad: new FormControl<PrioridadReclamo | ''>('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  readonly formularioSeguimiento = new FormGroup({
    comentario: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(5),
      ],
    }),
  });

  readonly formularioEstado = new FormGroup({
    nuevoEstado: new FormControl<EstadoReclamo | ''>('', {
      nonNullable: true,
      validators: [Validators.required],
    }),

    detalle: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(5),
      ],
    }),
  });

  ngOnInit(): void {
    this.cargarReclamo();

    if (this.esAdmin) {
      this.cargarResponsables();
    }
  }

  cargarReclamo(): void {
    this.cargando.set(true);
    this.error.set(null);

    this.reclamosService
      .obtener(this.idExterno())
      .subscribe({
        next: (reclamo) => {
          this.reclamo.set(reclamo);
          this.sincronizarFormularios(reclamo);
          this.cargando.set(false);
        },
        error: (error: ApiError) => {
          this.error.set(error.mensaje);
          this.cargando.set(false);
        },
      });
  }

  onAsignar(): void {
    if (this.formularioAsignacion.invalid) {
      this.formularioAsignacion.markAllAsTouched();
      return;
    }

    const reclamo = this.reclamo();

    if (reclamo === null) {
      return;
    }

    this.iniciarOperacion('asignacion');

    this.reclamosService
      .asignarResponsable(
        reclamo.idExterno,
        this.formularioAsignacion.getRawValue()
      )
      .subscribe({
        next: (actualizado) => {
          this.finalizarOperacion(
            actualizado,
            'Responsable asignado correctamente.'
          );
        },
        error: (error: ApiError) => {
          this.fallarOperacion(error);
        },
      });
  }

  onCambiarPrioridad(): void {
    if (this.formularioPrioridad.invalid) {
      this.formularioPrioridad.markAllAsTouched();
      return;
    }

    const reclamo = this.reclamo();
    const prioridad =
      this.formularioPrioridad.controls.prioridad.value;

    if (reclamo === null || !prioridad) {
      return;
    }

    this.iniciarOperacion('prioridad');

    this.reclamosService
      .cambiarPrioridad(reclamo.idExterno, {
        prioridad,
      })
      .subscribe({
        next: (actualizado) => {
          this.finalizarOperacion(
            actualizado,
            'Prioridad actualizada correctamente.'
          );
        },
        error: (error: ApiError) => {
          this.fallarOperacion(error);
        },
      });
  }

  onAgregarSeguimiento(): void {
    if (this.formularioSeguimiento.invalid) {
      this.formularioSeguimiento.markAllAsTouched();
      return;
    }

    const reclamo = this.reclamo();

    if (reclamo === null) {
      return;
    }

    this.iniciarOperacion('seguimiento');

    this.reclamosService
      .agregarSeguimiento(reclamo.idExterno, {
        comentario:
          this.formularioSeguimiento.controls.comentario.value.trim(),
      })
      .subscribe({
        next: (actualizado) => {
          this.formularioSeguimiento.reset();

          this.finalizarOperacion(
            actualizado,
            'Avance registrado correctamente.'
          );
        },
        error: (error: ApiError) => {
          this.fallarOperacion(error);
        },
      });
  }

  onCambiarEstado(): void {
    if (this.formularioEstado.invalid) {
      this.formularioEstado.markAllAsTouched();
      return;
    }

    const reclamo = this.reclamo();
    const valores = this.formularioEstado.getRawValue();

    if (reclamo === null || !valores.nuevoEstado) {
      return;
    }

    this.iniciarOperacion('estado');

    this.reclamosService
      .cambiarEstado(reclamo.idExterno, {
        nuevoEstado: valores.nuevoEstado,
        detalle: valores.detalle.trim(),
      })
      .subscribe({
        next: (actualizado) => {
          this.finalizarOperacion(
            actualizado,
            'Estado actualizado correctamente.'
          );
        },
        error: (error: ApiError) => {
          this.fallarOperacion(error);
        },
      });
  }

  mostrarTexto(valor: string): string {
    const texto = valor
      .replaceAll('_', ' ')
      .toLowerCase();

    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }

  claseEstado(estado: EstadoReclamo): string {
    return `estado estado--${estado.toLowerCase()}`;
  }

  clasePrioridad(prioridad: PrioridadReclamo): string {
    return `prioridad prioridad--${prioridad.toLowerCase()}`;
  }

  claseSeguimiento(tipo: TipoSeguimiento): string {
    return `linea-tiempo__icono linea-tiempo__icono--${tipo.toLowerCase()}`;
  }

  cerrarMensaje(): void {
    this.mensaje.set(null);
  }

  cerrarErrorAccion(): void {
    this.errorAccion.set(null);
  }

  private cargarResponsables(): void {
    this.usuariosService.listar().subscribe({
      next: (usuarios) => {
        this.responsables.set(
          usuarios.filter((usuario) => usuario.activo)
        );
      },
      error: () => {
        this.responsables.set([]);
      },
    });
  }

  private sincronizarFormularios(reclamo: Reclamo): void {
    this.formularioAsignacion.controls.idResponsableExterno
      .setValue(reclamo.idResponsable ?? '');

    this.formularioPrioridad.controls.prioridad
      .setValue(reclamo.prioridad);

    const siguienteEstado =
      this.estadosDisponibles()[0] ?? '';

    this.formularioEstado.reset({
      nuevoEstado: siguienteEstado,
      detalle: '',
    });
  }

  private iniciarOperacion(nombre: string): void {
    this.operacion.set(nombre);
    this.errorAccion.set(null);
    this.mensaje.set(null);
  }

  private finalizarOperacion(
    actualizado: Reclamo,
    mensaje: string
  ): void {
    this.reclamo.set(actualizado);
    this.sincronizarFormularios(actualizado);
    this.operacion.set(null);
    this.mensaje.set(mensaje);
  }

  private fallarOperacion(error: ApiError): void {
    this.operacion.set(null);
    this.errorAccion.set(error.mensaje);
  }
}
