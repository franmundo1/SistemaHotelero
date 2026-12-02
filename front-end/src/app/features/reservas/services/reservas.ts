import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Api } from '../../../core/services/api';
import {
  CancelarReservaRequest,
  Reserva,
  ReservaRequest,
} from '../models/reserva';

export interface OpcionExtension {
  numero: string; tipo: string; capacidad: number; precioPorNoche: number;
  diferenciaPorNoche: number; adicional: number; totalEstadia: number; saldoPendiente: number;
}
export interface SimulacionExtension {
  salidaActual: string; salidaNueva: string; noches: number;
  actual: OpcionExtension | null; alternativas: OpcionExtension[];
}
export interface PeriodoReserva {
  habitacion: string; entrada: string; salida: string; precioPorNoche: number; trasladoConfirmado: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class ReservasService {
  private readonly api = inject(Api);
  private readonly url = '/api/reservas';

  create(reserva: ReservaRequest): Observable<Reserva> {
    return this.api.post<Reserva>(this.url, reserva);
  }

  listar(): Observable<Reserva[]> {
    return this.api.get<Reserva[]>(this.url);
  }

  listarConfirmadas(): Observable<Reserva[]> {
    return this.api.get<Reserva[]>(`${this.url}/confirmadas`);
  }

  cancelar(
    idExterno: string,
    motivoCancelacion: string
  ): Observable<Reserva> {
    const datos: CancelarReservaRequest = {
      motivoCancelacion,
    };

    return this.api.patch<Reserva>(
      `${this.url}/${idExterno}/cancelar`,
      datos
    );
  }

  listarEnCurso(): Observable<Reserva[]> {
    return this.api.get<Reserva[]>(`${this.url}/en-curso`);
  }

  obtener(id: string): Observable<Reserva> { return this.api.get<Reserva>(`${this.url}/${id}`); }
  simularExtension(id: string, fechaSalida: string): Observable<SimulacionExtension> {
    return this.api.get<SimulacionExtension>(`${this.url}/${id}/extension`, { fechaSalida });
  }
  periodos(id: string): Observable<PeriodoReserva[]> { return this.api.get<PeriodoReserva[]>(`${this.url}/${id}/extension/periodos`); }
  confirmarExtension(id: string, fechaSalidaActual: string, fechaSalida: string, numeroHabitacion: string, precioPorNoche: number): Observable<void> {
    return this.api.post<void>(`${this.url}/${id}/extension`, { fechaSalidaActual, fechaSalida, numeroHabitacion, precioPorNoche });
  }
  confirmarTraslado(id: string): Observable<void> { return this.api.post<void>(`${this.url}/${id}/extension/traslado`, {}); }
}
