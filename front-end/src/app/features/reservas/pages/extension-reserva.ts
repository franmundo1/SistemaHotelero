import { CurrencyPipe, DatePipe, NgTemplateOutlet } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiError } from '../../../core/models/api-error';
import { Reserva } from '../models/reserva';
import { OpcionExtension, PeriodoReserva, ReservasService, SimulacionExtension } from '../services/reservas';

@Component({
  selector: 'app-extension-reserva', imports: [FormsModule, CurrencyPipe, DatePipe, RouterLink, NgTemplateOutlet],
  templateUrl: './extension-reserva.html', styleUrl: './extension-reserva.css',
})
export class ExtensionReserva implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly servicio = inject(ReservasService);
  id = '';
  fechaSalida = '';
  readonly reserva = signal<Reserva | null>(null);
  readonly periodos = signal<PeriodoReserva[]>([]);
  readonly simulacion = signal<SimulacionExtension | null>(null);
  readonly cargando = signal(false);
  readonly error = signal('');
  readonly mensaje = signal('');

  hayTrasladoPendiente(): boolean { return this.periodos().some((periodo) => !periodo.trasladoConfirmado); }

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => { this.id = params.get('id') || ''; this.cargar(); });
  }

  cargar(): void {
    this.servicio.obtener(this.id).subscribe({ next: (reserva) => this.reserva.set(reserva), error: (error: ApiError) => this.error.set(error.mensaje) });
    this.servicio.periodos(this.id).subscribe({ next: (periodos) => this.periodos.set(periodos), error: (error: ApiError) => this.error.set(error.mensaje) });
  }

  consultar(): void {
    const reserva = this.reserva();
    if (!reserva || !this.fechaSalida || this.fechaSalida <= reserva.fechaSalida) { this.error.set('Elegí una fecha posterior a la salida actual.'); return; }
    this.error.set(''); this.mensaje.set(''); this.simulacion.set(null); this.cargando.set(true);
    this.servicio.simularExtension(this.id, this.fechaSalida).subscribe({
      next: (resultado) => { this.simulacion.set(resultado); this.cargando.set(false); },
      error: (error: ApiError) => { this.error.set(error.mensaje); this.cargando.set(false); },
    });
  }

  confirmar(opcion: OpcionExtension): void {
    const resultado = this.simulacion();
    if (!resultado) return;
    this.cargando.set(true); this.error.set('');
    this.servicio.confirmarExtension(this.id, resultado.salidaActual, resultado.salidaNueva, opcion.numero, opcion.precioPorNoche).subscribe({
      next: () => { this.cargando.set(false); this.simulacion.set(null); this.fechaSalida = ''; this.mensaje.set('La reserva se extendió correctamente.'); this.cargar(); },
      error: (error: ApiError) => { this.cargando.set(false); this.simulacion.set(null); this.error.set(error.mensaje); },
    });
  }

  trasladar(): void {
    this.cargando.set(true); this.error.set('');
    this.servicio.confirmarTraslado(this.id).subscribe({
      next: () => { this.cargando.set(false); this.mensaje.set('Traslado confirmado.'); this.cargar(); },
      error: (error: ApiError) => { this.cargando.set(false); this.error.set(error.mensaje); },
    });
  }
}
