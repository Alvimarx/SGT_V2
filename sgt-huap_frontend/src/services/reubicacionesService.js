// reubicacionesService.js
// Bandeja de reubicaciones (It-A, RF3): cuando una rotativa de mayor prioridad
// absorbe el turno de otra, el funcionario desplazado queda PENDIENTE de reubicar.

import axiosInstance from '../utils/axiosConfig';

const API_BASE = '/reubicaciones';

export const reubicacionesService = {

    /**
     * GET /reubicaciones?servicioId=&estado= — lista por servicio, opcionalmente
     * filtrada por estado (PENDIENTE | RESUELTA | DESCARTADA).
     */
    getByServicio: async (servicioId, estado = null) => {
        const params = { servicioId };
        if (estado) params.estado = estado;
        const res = await axiosInstance.get(API_BASE, { params });
        return Array.isArray(res.data) ? res.data : [];
    },

    /** PUT /reubicaciones/{id}/resolver — asigna al desplazado un turno VACANTE. */
    resolver: async (id, idTurno) => {
        const res = await axiosInstance.put(`${API_BASE}/${id}/resolver`, { idTurno: Number(idTurno) });
        return res.data;
    },

    /** PUT /reubicaciones/{id}/descartar — descarta con nota opcional. */
    descartar: async (id, nota = null) => {
        const res = await axiosInstance.put(`${API_BASE}/${id}/descartar`, nota ? { nota } : {});
        return res.data;
    },
};

export default reubicacionesService;
