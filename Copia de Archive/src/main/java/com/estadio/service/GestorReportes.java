

/**
 * Coordina la generación, encolado y persistencia de reportes de venta.
 *
 * MEJORAS:
 *  - Validación de inputs (Categoria null, lista null/vacía).
 *  - Verificación de consistencia: todos los boletos deben pertenecer a la categoría indicada.
 *  - Si el guardado en disco falla, el reporte se desencola (consistencia entre cola y archivo).
 */

package com.estadio.service;

import com.estadio.datastructures.ColaReportes; // Importación apuntando a tu clase manual
import com.estadio.model.Boleto;
import com.estadio.model.Categoria;
import com.estadio.model.ReporteVenta;
import com.estadio.repository.ReporteRepository;

import java.io.IOException;
import java.util.List;

/**
 * Coordina la generación, encolado y persistencia de reportes de venta.
 *
 * MEJORAS APLICADAS:
 * - Validación de inputs (Categoria null, lista null/vacía).
 * - Verificación de consistencia: todos los boletos deben pertenecer a la categoría indicada.
 * - Bug FIFO solucionado: Se intenta persistir ANTES de encolar.
 * - Integración estricta con la estructura manual ColaReportes.
 */
public class GestorReportes 
{

    private final ColaReportes colaReportes = new ColaReportes();
    private final ReporteRepository repositorio;
    
    // Variable auxiliar para llevar el conteo, ya que ColaReportes no tiene método tamanio()
    private int contadorReportes = 0; 

    public GestorReportes(ReporteRepository repositorio) 
    {
        if (repositorio == null) throw new IllegalArgumentException("ReporteRepository no puede ser null.");
        this.repositorio = repositorio;
    }

    public ReporteVenta generarYGuardarReporte(Categoria categoria, List<Boleto> boletos, String eventoId)
            throws IOException 
    {

        // ── Validación de inputs ─────────────────────────────
        if (categoria == null) 
        {
            throw new IllegalArgumentException("La categoría no puede ser null.");
        }
        if (boletos == null || boletos.isEmpty()) 
        {
            throw new IllegalArgumentException(
                "La lista de boletos no puede ser null ni vacía.");
        }

        // ── Verificación de consistencia ─────────────────────
        for (Boleto b : boletos) {
            if (b == null) {
                throw new IllegalArgumentException("La lista contiene un boleto null.");
            }
            if (!b.getCategoria().equals(categoria)) {
                throw new IllegalArgumentException(
                    "Inconsistencia: el boleto " + b.getIdBoleto() +
                    " pertenece a la categoría " + b.getCategoria() +
                    " pero se esperaba " + categoria + ".");
            }
        }

        // ── Generar reporte (AÚN NO SE ENCOLA) ────────────────
        ReporteVenta reporte = new ReporteVenta(categoria, boletos);

        // ── Persistir primero para evitar la pérdida de datos (Bug FIFO) ──
        try 
        {
            // 1. Intentar persistir en disco
            repositorio.guardar(reporte);
            
            // 2. Intentar persistir en base de datos
            ReporteRepository.guardarReporte(reporte, eventoId);
            
            // 3. Si todo salió bien, ahora sí lo encolamos usando el método de tu clase
            colaReportes.Encolar(reporte);
            contadorReportes++; // Actualizamos el tamaño manualmente
            
        } catch (IOException ex) 
        {
            System.out.println("Fallo al escribir en disco. El reporte fue abortado y no entró a la cola.");
            throw ex;
        } catch (Exception ex) 
        {
            System.out.println("Fallo al guardar en Base de Datos. El reporte fue abortado y no entró a la cola.");
            throw new RuntimeException("Falla en BD", ex);
        }

        return reporte;
    }

    public ReporteVenta extraerSiguienteReporte() 
    {
        // Se usa tu método Desencolar con mayúscula
        ReporteVenta extraido = colaReportes.Desencolar();
        
        if (extraido != null) 
        {
            contadorReportes--; // Restamos al contador solo si realmente sacamos algo
        }
        
        return extraido;
    }

    public ColaReportes getColaReportes() 
    {
        
        return colaReportes; 
    }
    
    public int totalReportesEnCola() 
    { 
        return contadorReportes; 
    }
}