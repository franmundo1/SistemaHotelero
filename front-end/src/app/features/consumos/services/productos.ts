import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Api } from '../../../core/services/api';
import { Producto } from '../models/consumo';

@Injectable({
  providedIn: 'root',
})
export class ProductosService {
  private readonly api = inject(Api);

  listar(): Observable<Producto[]> {
    return this.api.get<Producto[]>('/api/productos');
  }

  listarAdministracion(): Observable<Producto[]> {
    return this.api.get<Producto[]>('/api/productos/admin');
  }

  crear(producto: Omit<Producto, 'idExterno'>): Observable<Producto> {
    return this.api.post<Producto>('/api/productos', producto);
  }

  actualizar(id: string, producto: Omit<Producto, 'idExterno'>): Observable<Producto> {
    return this.api.patch<Producto>(`/api/productos/${id}/datos`, producto);
  }

  cambiarActivo(id: string, activo: boolean): Observable<Producto> {
    return this.api.patch<Producto>(`/api/productos/${id}/activo`, {}, { activo });
  }

  ingresarStock(id: string, cantidad: number): Observable<Producto> {
    return this.api.post<Producto>(`/api/productos/${id}/ingresos-stock`, { cantidad });
  }
}
