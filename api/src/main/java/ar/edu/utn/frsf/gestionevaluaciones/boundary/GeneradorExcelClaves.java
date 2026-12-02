package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportacionCandidatosExcelDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** CU025 paso 16: arma el archivo .xls (formato HSSF) con los candidatos y sus claves de ingreso. */
@Component
public class GeneradorExcelClaves {

    private static final String[] COLUMNAS =
            {"Apellido", "Nombre", "Tipo de Documento", "Número de Documento", "Clave de Ingreso"};

    /**
     * Genera el contenido del archivo.
     *
     * @param exportacion candidatos y claves persistidos de la evaluación
     * @return los bytes del .xls
     * @throws IOException si no se puede escribir el libro
     */
    public byte[] generar(ExportacionCandidatosExcelDTO exportacion) throws IOException {
        try (HSSFWorkbook libro = new HSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            libro.createInformationProperties();
            libro.getSummaryInformation().setTitle("Candidatos y claves de ingreso");
            Sheet hoja = libro.createSheet("Candidatos");
            CellStyle estiloEncabezado = libro.createCellStyle();
            Font negrita = libro.createFont();
            negrita.setBold(true);
            estiloEncabezado.setFont(negrita);
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS.length; i++) {
                encabezado.createCell(i).setCellValue(COLUMNAS[i]);
                encabezado.getCell(i).setCellStyle(estiloEncabezado);
            }
            int fila = 1;
            for (CandidatoClaveDTO c : exportacion.getCandidatos()) {
                Row row = hoja.createRow(fila++);
                row.createCell(0).setCellValue(c.getApellido());
                row.createCell(1).setCellValue(c.getNombre());
                row.createCell(2).setCellValue(c.getTipoDocumento().name());
                row.createCell(3).setCellValue(c.getNroDocumento());
                row.createCell(4).setCellValue(c.getClaveIngreso());
            }
            for (int i = 0; i < COLUMNAS.length; i++) {
                hoja.autoSizeColumn(i);
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }
}
