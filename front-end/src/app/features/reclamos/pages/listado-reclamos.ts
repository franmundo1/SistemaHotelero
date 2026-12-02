import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ROLES } from '../../../core/auth/roles';
import { SesionService } from '../../../core/auth/sesion.service';
import { ApiError } from '../../../core/models/api-error';
import { Usuario } from '../../usuarios/models/usuario';
import { UsuariosService } from '../../usuarios/services/usuarios';
import {
  CATEGORIAS_RECLAMO,
  CategoriaReclamo,
  ESTADOS_RECLAMO,
  EstadoReclamo,
  FiltrosReclamo,
  PRIORIDADES_RECLAMO,
  PrioridadReclamo,
  Reclamo,
} from '../models/reclamo';
import { ReclamosService } from '../services/reclamos';

@Component({
  selector: 'app-listado-reclamos',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './listado-reclamos.html',
  styleUrl: './listado-reclamos.css',
})
export class ListadoReclamos implements OnInit {
  private readonly reclamosService = inject(ReclamosService);
  private readonly usuariosService = inject(UsuariosService);
  private readonly sesionService = inject(SesionService);

  readonly reclamos = signal<Reclamo[]>([]);
  readonly responsables = signal<Usuario[]>([]);

  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  readonly estados = ESTADOS_RECLAMO;
  readonly prioridades = PRIORIDADES_RECLAMO;
  readonly categorias = CATEGORIAS_RECLAMO;

  readonly esAdmin = this.sesionService.tieneAlgunRol([
    ROLES.ADMIN,
  ]);

  readonly puedeCrear = this.sesionService.tieneAlgunRol([
    ROLES.ADMIN,
    ROLES.RECEPCIONISTA,
  ]);

  readonly filtros = new FormGroup({
    estado: new FormControl<EstadoReclamo | ''>('', {
      nonNullable: true,
    }),

    prioridad: new FormControl<PrioridadReclamo | ''>('', {
      nonNullable: true,
    }),

    categoria: new FormControl<CategoriaReclamo | ''>('', {
      nonNullable: true,
    }),

    idResponsable: new FormControl('', {
      nonNullable: true,
    }),

    sinResponsable: new FormControl(false, {
      nonNullable: true,
    }),

    desde: new FormControl('', {
      nonNullable: true,
    }),

    hasta: new FormControl('', {
      nonNullable: true,
    }),
  });

  ngOnInit(): void {
    this.cargarReclamos();

    if (this.esAdmin) {
      this.cargarResponsables();
    }
  }

  cargarReclamos(): void {
    this.cargando.set(true);
    this.error.set(null);

    const valores = this.filtros.getRawValue();
    const filtros: FiltrosReclamo = {};

    if (valores.estado) {
      filtros.estado = valores.estado;
    }

    if (valores.prioridad) {
      filtros.prioridad = valores.prioridad;
    }

    if (valores.categoria) {
      filtros.categoria = valores.categoria;
    }

    if (valores.sinResponsable) {
      filtros.sinResponsable = true;
    } else if (valores.idResponsable) {
      filtros.idResponsable = valores.idResponsable;
    }

    if (valores.desde) {
      filtros.desde = valores.desde;
    }

    if (valores.hasta) {
      filtros.hasta = valores.hasta;
    }

    this.reclamosService.listar(filtros).subscribe({
      next: (reclamos) => {
        this.reclamos.set(reclamos);
        this.cargando.set(false);
      },
      error: (error: ApiError) => {
        this.error.set(error.mensaje);
        this.cargando.set(false);
      },
    });
  }

  aplicarFiltros(): void {
    this.cargarReclamos();
  }

  limpiarFiltros(): void {
    this.filtros.reset();
    this.cargarReclamos();
  }

  mostrarTexto(valor: string): string {
    const texto = valor.replaceAll('_', ' ').toLowerCase();

    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }

  claseEstado(estado: EstadoReclamo): string {
    return `estado estado--${estado.toLowerCase()}`;
  }

  clasePrioridad(prioridad: PrioridadReclamo): string {
    return `prioridad prioridad--${prioridad.toLowerCase()}`;
  }

  private cargarResponsables(): void {
    this.usuariosService.listar().subscribe({
      next: (usuarios) => {
        this.responsables.set(
          usuarios.filter((usuario) => usuario.activo)
        );
      },
      error: () => {
        /*
         * Si falla el listado de usuarios, igualmente se pueden
         * consultar reclamos con el resto de los filtros.
         */
        this.responsables.set([]);
      },
    });
  }
}
