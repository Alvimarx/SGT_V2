// ReubicacionesView — Bandeja de reubicaciones (It-A, RF3).
// Cuando una rotativa de mayor prioridad (ej. volante) absorbe el turno de otra
// (ej. turno fijo), el funcionario desplazado queda PENDIENTE de reubicar: la
// jefatura le asigna un turno alternativo VACANTE (ej. el domingo de la semana
// anterior o el sábado siguiente) o descarta la reubicación con una nota.

import { useEffect, useMemo, useState } from 'react';
import { ChevronLeft, ArrowRightLeft, Check, X, Clock, AlertCircle } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import reubicacionesService from '../../services/reubicacionesService';
import axiosInstance from '../../utils/axiosConfig';

const PA = {
    primary: '#0e7490', primarySoft: '#e0f2f7', ink: '#0f172a', ink2: '#334155',
    ink3: '#64748b', line: '#e2e8f0', surface: '#ffffff', surface2: '#f8fafc',
    warn: '#b45309', warnSoft: '#fef3c7', success: '#15803d', successSoft: '#dcfce7',
};

const ESTADOS = [
    { key: 'PENDIENTE', label: 'Pendientes' },
    { key: 'RESUELTA', label: 'Resueltas' },
    { key: 'DESCARTADA', label: 'Descartadas' },
];

const fmtFecha = (iso) => {
    if (!iso) return '—';
    const [y, m, d] = iso.split('-').map(Number);
    const meses = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
    return `${d} ${meses[m - 1]} ${y}`;
};

const hora = (h) => {
    if (!h) return '';
    if (Array.isArray(h)) return `${String(h[0]).padStart(2, '0')}:${String(h[1]).padStart(2, '0')}`;
    return String(h).substring(0, 5);
};

export default function ReubicacionesView({ onBack }) {
    const { user } = useAuth();
    const servicioId = user?.servicioId;

    const [estado, setEstado] = useState('PENDIENTE');
    const [items, setItems] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [err, setErr] = useState('');
    const [flash, setFlash] = useState('');
    // id de la reubicación cuyo panel "resolver" está abierto + turnos vacantes.
    const [resolviendo, setResolviendo] = useState(null);
    const [vacantes, setVacantes] = useState([]);
    const [cargandoVac, setCargandoVac] = useState(false);

    const cargar = async () => {
        if (!servicioId) return;
        setCargando(true);
        setErr('');
        try {
            setItems(await reubicacionesService.getByServicio(servicioId, estado));
        } catch (e) {
            setErr(e?.response?.data?.error || e.message || 'Error al cargar reubicaciones.');
        } finally {
            setCargando(false);
        }
    };

    useEffect(() => { cargar(); /* eslint-disable-next-line react-hooks/exhaustive-deps */ }, [servicioId, estado]);

    const abrirResolver = async (reub) => {
        setResolviendo(reub.idReubicacion);
        setCargandoVac(true);
        try {
            const res = await axiosInstance.get(`/turnos/servicio/${servicioId}/sin-asignar`);
            setVacantes(Array.isArray(res.data) ? res.data : []);
        } catch {
            setVacantes([]);
        } finally {
            setCargandoVac(false);
        }
    };

    const resolver = async (reub, idTurno) => {
        try {
            await reubicacionesService.resolver(reub.idReubicacion, idTurno);
            setFlash(`Reubicación de ${reub.funcionarioDesplazado} resuelta.`);
            setResolviendo(null);
            cargar();
        } catch (e) {
            setErr(e?.response?.data?.error || e.message || 'No se pudo resolver.');
        }
    };

    const descartar = async (reub) => {
        const nota = window.prompt('Nota para el descarte (opcional):') ?? null;
        try {
            await reubicacionesService.descartar(reub.idReubicacion, nota);
            setFlash('Reubicación descartada.');
            cargar();
        } catch (e) {
            setErr(e?.response?.data?.error || e.message || 'No se pudo descartar.');
        }
    };

    // Vacantes ordenadas por cercanía a la fecha original de la reubicación abierta.
    const vacantesOrdenadas = useMemo(() => {
        const reub = items.find(r => r.idReubicacion === resolviendo);
        const ref = reub?.fechaOriginal ? new Date(reub.fechaOriginal) : null;
        const lista = [...vacantes];
        if (ref) {
            lista.sort((a, b) =>
                Math.abs(new Date(a.diaInicioTurno) - ref) - Math.abs(new Date(b.diaInicioTurno) - ref));
        }
        return lista.slice(0, 12);
    }, [vacantes, resolviendo, items]);

    useEffect(() => {
        if (!flash) return;
        const t = setTimeout(() => setFlash(''), 3500);
        return () => clearTimeout(t);
    }, [flash]);

    return (
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column', background: PA.surface2, minHeight: '100vh' }}>
            {/* Header */}
            <div style={{ background: PA.surface, borderBottom: `1px solid ${PA.line}`, padding: '14px 16px', display: 'flex', alignItems: 'center', gap: 10 }}>
                <button onClick={onBack} style={{ background: 'none', border: 'none', cursor: 'pointer', display: 'flex', padding: 4 }}>
                    <ChevronLeft size={22} color={PA.ink} />
                </button>
                <div>
                    <div style={{ fontWeight: 800, fontSize: 17, color: PA.ink, display: 'flex', alignItems: 'center', gap: 8 }}>
                        <ArrowRightLeft size={18} color={PA.primary} /> Reubicaciones
                    </div>
                    <div style={{ fontSize: 12, color: PA.ink3 }}>
                        Funcionarios desplazados por precedencia de rotativas (ej. volante)
                    </div>
                </div>
            </div>

            {/* Tabs de estado */}
            <div style={{ display: 'flex', gap: 8, padding: '12px 16px 0' }}>
                {ESTADOS.map(e => (
                    <button key={e.key} onClick={() => setEstado(e.key)} style={{
                        padding: '7px 14px', borderRadius: 99, fontSize: 12.5, fontWeight: 800, cursor: 'pointer',
                        border: `1.5px solid ${estado === e.key ? PA.primary : PA.line}`,
                        background: estado === e.key ? PA.primarySoft : PA.surface,
                        color: estado === e.key ? PA.primary : PA.ink3,
                    }}>
                        {e.label}
                    </button>
                ))}
            </div>

            {flash && (
                <div style={{ margin: '10px 16px 0', background: PA.successSoft, color: PA.success, borderRadius: 10, padding: '9px 12px', fontSize: 13, fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Check size={14} /> {flash}
                </div>
            )}
            {err && (
                <div style={{ margin: '10px 16px 0', background: PA.warnSoft, color: PA.warn, borderRadius: 10, padding: '9px 12px', fontSize: 13, fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <AlertCircle size={14} /> {err}
                </div>
            )}

            {/* Lista */}
            <div style={{ flex: 1, overflowY: 'auto', padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
                {cargando ? (
                    <div style={{ textAlign: 'center', color: PA.ink3, fontSize: 13, fontWeight: 600, padding: '30px 0' }}>Cargando…</div>
                ) : items.length === 0 ? (
                    <div style={{ textAlign: 'center', color: PA.ink3, fontSize: 13, fontWeight: 600, padding: '30px 0' }}>
                        No hay reubicaciones {ESTADOS.find(e => e.key === estado)?.label.toLowerCase()}.
                    </div>
                ) : items.map(r => (
                    <div key={r.idReubicacion} style={{ background: PA.surface, border: `1px solid ${PA.line}`, borderRadius: 12, padding: 14 }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                            <div style={{ minWidth: 0 }}>
                                <div style={{ fontWeight: 800, fontSize: 14.5, color: PA.ink }}>{r.funcionarioDesplazado}</div>
                                <div style={{ fontSize: 12, color: PA.ink2, marginTop: 3 }}>
                                    Cedió el <strong>{fmtFecha(r.fechaOriginal)}</strong> ({r.horasCedidas} h) de «{r.rotativaOrigen}»
                                    {r.rotativaGanadora ? <> ante «{r.rotativaGanadora}»</> : null}
                                </div>
                                {r.nota && <div style={{ fontSize: 11.5, color: PA.ink3, marginTop: 4 }}>{r.nota}</div>}
                                {r.estado === 'RESUELTA' && r.fechaResolucion && (
                                    <div style={{ fontSize: 12, color: PA.success, fontWeight: 700, marginTop: 4, display: 'flex', alignItems: 'center', gap: 5 }}>
                                        <Check size={13} /> Reubicado al {fmtFecha(r.fechaResolucion)}
                                    </div>
                                )}
                            </div>
                            <span style={{
                                flexShrink: 0, fontSize: 10.5, fontWeight: 800, borderRadius: 99, padding: '3px 9px',
                                background: r.estado === 'PENDIENTE' ? PA.warnSoft : r.estado === 'RESUELTA' ? PA.successSoft : PA.surface2,
                                color: r.estado === 'PENDIENTE' ? PA.warn : r.estado === 'RESUELTA' ? PA.success : PA.ink3,
                            }}>
                                {r.estado}
                            </span>
                        </div>

                        {r.estado === 'PENDIENTE' && (
                            <div style={{ marginTop: 10 }}>
                                {resolviendo === r.idReubicacion ? (
                                    <div style={{ background: PA.surface2, borderRadius: 10, padding: 10 }}>
                                        <div style={{ fontSize: 12, fontWeight: 800, color: PA.ink2, marginBottom: 8, display: 'flex', alignItems: 'center', gap: 5 }}>
                                            <Clock size={13} /> Elige un turno vacante (ordenados por cercanía a la fecha cedida)
                                        </div>
                                        {cargandoVac ? (
                                            <div style={{ fontSize: 12, color: PA.ink3 }}>Buscando vacantes…</div>
                                        ) : vacantesOrdenadas.length === 0 ? (
                                            <div style={{ fontSize: 12, color: PA.ink3 }}>No hay turnos vacantes en el servicio.</div>
                                        ) : (
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                                                {vacantesOrdenadas.map(t => {
                                                    const idTurno = t.id ?? t.idTurno;
                                                    return (
                                                        <button key={idTurno} onClick={() => resolver(r, idTurno)} style={{
                                                            display: 'flex', alignItems: 'center', gap: 8, textAlign: 'left',
                                                            background: PA.surface, border: `1.5px solid ${PA.line}`, borderRadius: 9,
                                                            padding: '8px 10px', cursor: 'pointer', fontSize: 12.5, fontWeight: 700, color: PA.ink,
                                                        }}>
                                                            <span style={{ flex: 1 }}>
                                                                {fmtFecha(t.diaInicioTurno)} · {hora(t.horaInicio)}–{hora(t.horaFin)}
                                                                {t.nombrePuesto ? ` · ${t.nombrePuesto}` : ''}
                                                                {t.nombreTipoTurno ? ` · ${t.nombreTipoTurno}` : ''}
                                                            </span>
                                                            <Check size={14} color={PA.primary} />
                                                        </button>
                                                    );
                                                })}
                                            </div>
                                        )}
                                        <button onClick={() => setResolviendo(null)} style={{
                                            marginTop: 8, background: 'none', border: 'none', cursor: 'pointer',
                                            color: PA.ink3, fontSize: 12, fontWeight: 700, display: 'flex', alignItems: 'center', gap: 4,
                                        }}>
                                            <X size={12} /> Cerrar
                                        </button>
                                    </div>
                                ) : (
                                    <div style={{ display: 'flex', gap: 8 }}>
                                        <button onClick={() => abrirResolver(r)} style={{
                                            flex: 1, padding: '9px 0', borderRadius: 9, border: 'none',
                                            background: PA.primary, color: '#fff', fontSize: 13, fontWeight: 800, cursor: 'pointer',
                                        }}>
                                            Reubicar
                                        </button>
                                        <button onClick={() => descartar(r)} style={{
                                            padding: '9px 14px', borderRadius: 9, border: `1.5px solid ${PA.line}`,
                                            background: PA.surface, color: PA.ink3, fontSize: 13, fontWeight: 800, cursor: 'pointer',
                                        }}>
                                            Descartar
                                        </button>
                                    </div>
                                )}
                            </div>
                        )}
                    </div>
                ))}
            </div>
        </div>
    );
}
