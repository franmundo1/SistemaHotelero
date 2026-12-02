import { DatePipe } from '@angular/common';
import {
  Component,
  computed,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiError } from '../../../core/models/api-error';
import { Huesped } from '../../huespedes/models/huesped';
import { HuespedesService } from '../../huespedes/services/huespedes';
import { Reserva } from '../../reservas/models/reserva';
import { ReservasService } from '../../reservas/services/reservas';
import {
  CATEGORIAS_RECLAMO,
  CategoriaReclamo,
  PRIORIDADES_RECLAMO,
  PrioridadReclamo,
} from '../models/reclamo';
import { ReclamosService } from '../services/reclamos';

@Component({
  selector: 'app-nuevo-reclamo',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './nuevo-reclamo.html',
  styleUrl: './nuevo-reclamo.css',
})
export class NuevoReclamo implements OnInit {
  private readonly reclamosService = inject(ReclamosService);
  private readonly huespedesService = inject(HuespedesService);
  private readonly reservasService = inject(ReservasService);
  private readonly router = inject(Router);

  readonly huespedes = signal<Huesped[]>([]);
  readonly reservas = signal<Reserva[]>([]);

  readonly huespedSeleccionado = signal('');
  readonly busquedaHuesped = signal('');
  readonly mostrarResultadosHuesped = signal(false);

  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly errorGuardar = signal<string | null>(null);

  readonly categorias = CATEGORIAS_RECLAMO;
  readonly prioridades = PRIORIDADES_RECLAMO;

  readonly formulario = new FormGroup({
    idHuespedExterno: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),

    idReservaExterno: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),

    categoria: new FormControl<CategoriaReclamo | ''>('', {
      nonNullable: true,
      validators: [Validators.required],
    }),

    prioridad: new FormControl<PrioridadReclamo>('MEDIA', {
      nonNullable: true,
      validators: [Validators.required],
    }),

    descripcion: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(10),
      ],
    }),
  });

  readonly huespedesFiltrados = computed(() => {
    const terminos = this.normalizarTexto(
      this.busquedaHuesped()
    )
      .split(/\s+/)
      .filter((termino) => termino.length > 0);

    const idsConReserva = new Set(
      this.reservas().map(
        (reserva) => reserva.idHuespedExterno
      )
    );

    const huespedesConReserva = this.huespedes().filter(
      (huesped) => idsConReserva.has(huesped.idExterno)
    );

    if (terminos.length === 0) {
      return huespedesConReserva;
    }

    return huespedesConReserva.filter((huesped) => {
      const datos = this.normalizarTexto(
        `${huesped.nombre} ${huesped.apellido} ${huesped.dni}`
      );

      return terminos.every((termino) =>
        datos.includes(termino)
      );
    });
  });

  readonly reservasDelHuesped = computed(() => {
    const idHuesped = this.huespedSeleccionado();

    if (!idHuesped) {
      return [];
    }

    return this.reservas().filter(
      (reserva) =>
        reserva.idHuespedExterno === idHuesped
    );
  });

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando.set(true);
    this.error.set(null);

    forkJoin({
      huespedes: this.huespedesService.getAllIncludingInactive(),
      reservas: this.reservasService.listar(),
    }).subscribe({
      next: ({ huespedes, reservas }) => {
        this.huespedes.set(huespedes);

        this.reservas.set(
          reservas.filter((reserva) => {
            const estado = reserva.estado.toUpperCase();

            return (
              estado === 'EN_CURSO'
              || estado === 'FINALIZADA'
            );
          })
        );

        this.cargando.set(false);
      },
      error: (error: ApiError) => {
        this.error.set(error.mensaje);
        this.cargando.set(false);
      },
    });
  }

  onBuscarHuesped(event: Event): void {
    const input = event.target as HTMLInputElement;

    this.busquedaHuesped.set(input.value);
    this.mostrarResultadosHuesped.set(true);
    this.huespedSeleccionado.set('');

    this.formulario.controls.idHuespedExterno.setValue('');
    this.formulario.controls.idReservaExterno.setValue('');
  }

  onEnfocarHuesped(): void {
    this.mostrarResultadosHuesped.set(true);
  }

  onSeleccionarHuesped(huesped: Huesped): void {
    this.huespedSeleccionado.set(huesped.idExterno);

    this.formulario.controls.idHuespedExterno.setValue(
      huesped.idExterno
    );
    this.formulario.controls.idHuespedExterno.markAsTouched();
    this.formulario.controls.idReservaExterno.setValue('');

    this.busquedaHuesped.set(
      `${huesped.apellido}, ${huesped.nombre} (DNI ${huesped.dni})`
    );

    this.mostrarResultadosHuesped.set(false);
  }

  onGuardar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();

    if (!valores.categoria) {
      return;
    }

    this.guardando.set(true);
    this.errorGuardar.set(null);

    this.reclamosService
      .crear({
        idHuespedExterno: valores.idHuespedExterno,
        idReservaExterno: valores.idReservaExterno,
        categoria: valores.categoria,
        prioridad: valores.prioridad,
        descripcion: valores.descripcion.trim(),
      })
      .subscribe({
        next: (reclamo) => {
          this.guardando.set(false);

          this.router.navigate([
            '/reclamos',
            reclamo.idExterno,
          ]);
        },
        error: (error: ApiError) => {
          this.errorGuardar.set(error.mensaje);
          this.guardando.set(false);
        },
      });
  }

  mostrarTexto(valor: string): string {
    const texto = valor
      .replaceAll('_', ' ')
      .toLowerCase();

    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }

  private normalizarTexto(valor: string): string {
    return valor
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .trim();
  }
}
