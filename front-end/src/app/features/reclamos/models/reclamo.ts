export type EstadoReclamo =
  | 'REGISTRADO'
  | 'EN_TRATAMIENTO'
  | 'RESUELTO'
  | 'CERRADO';

export type PrioridadReclamo =
  | 'BAJA'
  | 'MEDIA'
  | 'ALTA'
  | 'CRITICA';

export type CategoriaReclamo =
  | 'LIMPIEZA'
  | 'RUIDO'
  | 'FALLA_HABITACION'
  | 'SERVICIO_NO_BRINDADO'
  | 'CONSUMO_INCORRECTO'
  | 'DEMORA_ATENCION'
  | 'OTRO';

export type TipoSeguimiento =
  | 'CREACION'
  | 'ASIGNACION'
  | 'REASIGNACION'
  | 'CAMBIO_PRIORIDAD'
  | 'CAMBIO_ESTADO'
  | 'COMENTARIO'
  | 'SOLUCION'
  | 'RESPUESTA_HUESPED'
  | 'REAPERTURA';

export interface ReclamoSeguimiento {
  idExterno: string;
  tipo: TipoSeguimiento;
  estadoAnterior: EstadoReclamo | null;
  estadoNuevo: EstadoReclamo | null;
  comentario: string;
  idUsuarioExterno: string;
  usuario: string;
  fechaCreacion: string;
}

export interface Reclamo {
  idExterno: string;

  idReservaExterno: string;

  idHuespedExterno: string;
  huesped: string;

  numeroHabitacion: string;

  idUsuarioCreador: string;
  usuarioCreador: string;

  idResponsable: string | null;
  responsable: string | null;

  categoria: CategoriaReclamo;
  prioridad: PrioridadReclamo;
  estado: EstadoReclamo;

  descripcion: string;

  fechaCreacion: string;
  fechaActualizacion: string;

  seguimientos: ReclamoSeguimiento[];
}

export interface ReclamoRequest {
  idHuespedExterno: string;
  idReservaExterno: string;
  categoria: CategoriaReclamo;
  prioridad: PrioridadReclamo;
  descripcion: string;
}

export interface AsignacionReclamoRequest {
  idResponsableExterno: string;
}

export interface CambioPrioridadReclamoRequest {
  prioridad: PrioridadReclamo;
}

export interface CambioEstadoReclamoRequest {
  nuevoEstado: EstadoReclamo;
  detalle: string;
}

export interface SeguimientoRequest {
  comentario: string;
}

export interface FiltrosReclamo {
  estado?: EstadoReclamo;
  prioridad?: PrioridadReclamo;
  categoria?: CategoriaReclamo;
  idResponsable?: string;
  sinResponsable?: boolean;
  desde?: string;
  hasta?: string;
}

export const ESTADOS_RECLAMO: EstadoReclamo[] = [
  'REGISTRADO',
  'EN_TRATAMIENTO',
  'RESUELTO',
  'CERRADO',
];

export const PRIORIDADES_RECLAMO: PrioridadReclamo[] = [
  'BAJA',
  'MEDIA',
  'ALTA',
  'CRITICA',
];

export const CATEGORIAS_RECLAMO: CategoriaReclamo[] = [
  'LIMPIEZA',
  'RUIDO',
  'FALLA_HABITACION',
  'SERVICIO_NO_BRINDADO',
  'CONSUMO_INCORRECTO',
  'DEMORA_ATENCION',
  'OTRO',
];
