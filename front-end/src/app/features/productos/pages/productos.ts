import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { ROLES } from '../../../core/auth/roles';
import { SesionService } from '../../../core/auth/sesion.service';
import { ApiError } from '../../../core/models/api-error';
import { Producto } from '../../consumos/models/consumo';
import { ProductosService } from '../../consumos/services/productos';

@Component({
  selector: 'app-productos',
  imports: [FormsModule, CurrencyPipe],
  templateUrl: './productos.html',
  styleUrl: './productos.css',
})
export class Productos implements OnInit {
  private readonly servicio = inject(ProductosService);
  private readonly sesion = inject(SesionService);
  readonly esAdmin = this.sesion.tieneAlgunRol([ROLES.ADMIN]);
  readonly productos = signal<Producto[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly error = signal('');
  readonly mensaje = signal('');
  readonly errorModal = signal('');
  readonly editando = signal<Producto | null>(null);
  readonly formularioAbierto = signal(false);
  readonly productoStock = signal<Producto | null>(null);
  readonly productoDesactivar = signal<Producto | null>(null);
  readonly busqueda = signal('');
  readonly categoria = signal('');
  readonly estado = signal('');
  cantidad: number | null = null;
  datos = this.datosVacios();

  // Recepcion ve solo activos; admin puede buscar tambien los inactivos.
  readonly filtrados = computed(() => this.productos().filter((producto) =>
    producto.nombre.toLowerCase().includes(this.busqueda().trim().toLowerCase()) &&
    (!this.categoria() || producto.categoria === this.categoria()) &&
    (!this.estado() || String(producto.activo) === this.estado())
  ));

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    const consulta = this.esAdmin ? this.servicio.listarAdministracion() : this.servicio.listar();
    consulta.subscribe({
      next: (productos) => { this.productos.set(productos); this.cargando.set(false); },
      error: (error: ApiError) => { this.error.set(error.mensaje); this.cargando.set(false); },
    });
  }

  datosVacios(): Omit<Producto, 'idExterno'> {
    return { nombre: '', categoria: 'BEBIDA', precio: 0, stock: 0, activo: true };
  }

  abrirFormulario(producto?: Producto): void {
    this.editando.set(producto ?? null);
    this.datos = producto ? { nombre: producto.nombre, categoria: producto.categoria, precio: producto.precio, stock: producto.stock, activo: producto.activo } : this.datosVacios();
    this.errorModal.set('');
    this.formularioAbierto.set(true);
  }

  cerrar(): void {
    if (this.guardando()) return;
    this.formularioAbierto.set(false);
    this.productoStock.set(null);
    this.productoDesactivar.set(null);
    this.errorModal.set('');
  }

  guardar(form: NgForm): void {
    if (form.invalid || !this.datos.nombre.trim() || !Number.isInteger(this.datos.stock)) {
      form.control.markAllAsTouched();
      this.errorModal.set('Revisá los datos del producto.');
      return;
    }
    this.datos.nombre = this.datos.nombre.trim();
    this.guardando.set(true);
    this.errorModal.set('');
    const producto = this.editando();
    const solicitud = producto ? this.servicio.actualizar(producto.idExterno, this.datos) : this.servicio.crear(this.datos);
    solicitud.subscribe({
      next: () => { this.guardando.set(false); this.cerrar(); this.mensaje.set('Producto guardado correctamente.'); this.cargar(); },
      error: (error: ApiError) => { this.guardando.set(false); this.errorModal.set(error.mensaje); },
    });
  }

  abrirStock(producto: Producto): void {
    this.cantidad = null;
    this.errorModal.set('');
    this.productoStock.set(producto);
  }

  sumarStock(): void {
    const producto = this.productoStock();
    if (!producto || this.cantidad === null || !Number.isInteger(this.cantidad) || this.cantidad < 1) {
      this.errorModal.set('Ingresá una cantidad entera mayor a cero.');
      return;
    }
    this.guardando.set(true);
    this.errorModal.set('');
    this.servicio.ingresarStock(producto.idExterno, this.cantidad).subscribe({
      next: () => { this.guardando.set(false); this.cerrar(); this.mensaje.set('Stock actualizado correctamente.'); this.cargar(); },
      error: (error: ApiError) => { this.guardando.set(false); this.errorModal.set(error.mensaje); },
    });
  }

  cambiarEstado(producto: Producto, activo: boolean): void {
    this.guardando.set(true);
    this.errorModal.set('');
    this.servicio.cambiarActivo(producto.idExterno, activo).subscribe({
      next: () => { this.guardando.set(false); this.cerrar(); this.mensaje.set(activo ? 'Producto activado.' : 'Producto desactivado.'); this.cargar(); },
      error: (error: ApiError) => { this.guardando.set(false); if (this.productoDesactivar()) this.errorModal.set(error.mensaje); else this.error.set(error.mensaje); },
    });
  }
}
