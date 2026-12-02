import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Api } from '../../../core/services/api';
import {
  AsignacionReclamoRequest,
  CambioEstadoReclamoRequest,
  CambioPrioridadReclamoRequest,
  FiltrosReclamo,
  Reclamo,
  ReclamoRequest,
  SeguimientoRequest,
} from '../models/reclamo';

@Injectable({
  providedIn: 'root',
})
export class ReclamosService {
  private readonly api = inject(Api);
  private readonly url = '/api/reclamos';

  crear(datos: ReclamoRequest): Observable<Reclamo> {
    return this.api.post<Reclamo>(this.url, datos);
  }

  listar(filtros: FiltrosReclamo = {}): Observable<Reclamo[]> {
    const parametros: Record<string, string | boolean> = {};

    if (filtros.estado) {
      parametros['estado'] = filtros.estado;
    }

    if (filtros.prioridad) {
      parametros['prioridad'] = filtros.prioridad;
    }

    if (filtros.categoria) {
      parametros['categoria'] = filtros.categoria;
    }

    if (filtros.idResponsable) {
      parametros['idResponsable'] = filtros.idResponsable;
    }

    if (filtros.sinResponsable) {
      parametros['sinResponsable'] = true;
    }

    if (filtros.desde) {
      parametros['desde'] = filtros.desde;
    }

    if (filtros.hasta) {
      parametros['hasta'] = filtros.hasta;
    }

    return this.api.get<Reclamo[]>(
      this.url,
      parametros
    );
  }

  obtener(idExterno: string): Observable<Reclamo> {
    return this.api.get<Reclamo>(
      `${this.url}/${idExterno}`
    );
  }

  asignarResponsable(
    idExterno: string,
    datos: AsignacionReclamoRequest
  ): Observable<Reclamo> {
    return this.api.patch<Reclamo>(
      `${this.url}/${idExterno}/asignacion`,
      datos
    );
  }

  cambiarPrioridad(
    idExterno: string,
    datos: CambioPrioridadReclamoRequest
  ): Observable<Reclamo> {
    return this.api.patch<Reclamo>(
      `${this.url}/${idExterno}/prioridad`,
      datos
    );
  }

  cambiarEstado(
    idExterno: string,
    datos: CambioEstadoReclamoRequest
  ): Observable<Reclamo> {
    return this.api.patch<Reclamo>(
      `${this.url}/${idExterno}/estado`,
      datos
    );
  }

  agregarSeguimiento(
    idExterno: string,
    datos: SeguimientoRequest
  ): Observable<Reclamo> {
    return this.api.post<Reclamo>(
      `${this.url}/${idExterno}/seguimientos`,
      datos
    );
  }
}
