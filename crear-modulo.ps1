param (
    [Parameter(Mandatory=$true)]
    [string]$Nombre
)

# Detener el script ante cualquier error
$ErrorActionPreference = "Stop"

# Variantes del nombre. Ejemplo con "MetodoPago":
$NombrePascal = $Nombre.Substring(0,1).ToUpper() + $Nombre.Substring(1)          # MetodoPago  (clases)
$NombreCamel  = $Nombre.Substring(0,1).ToLower() + $Nombre.Substring(1)          # metodoPago  (variables)
$NombreLower  = $Nombre.ToLower()                                                # metodopago  (paquete y ruta)
$NombreTabla  = ($NombrePascal -creplace '([a-z0-9])([A-Z])', '$1_$2').ToLower() # metodo_pago (tabla)

$BasePackage = "com.casilleros.reserva_casilleros"
$Package     = "$BasePackage.$NombreLower"

$BasePath = Join-Path $PSScriptRoot "src/main/java/com/casilleros/reserva_casilleros/$NombreLower"

# -- No sobrescribir un modulo existente ---------------------------------------
if (Test-Path $BasePath) {
    Write-Host "El modulo '$NombrePascal' ya existe en: $BasePath" -ForegroundColor Red
    Write-Host "No se modifico ningun archivo." -ForegroundColor Red
    exit 1
}

# -- Guardar en UTF-8 sin BOM (con BOM, Java no compila) -----------------------
function Save-Archivo {
    param (
        [Parameter(ValueFromPipeline=$true)][string]$Contenido,
        [Parameter(Position=0)][string]$Ruta
    )
    process {
        $Utf8SinBom = New-Object System.Text.UTF8Encoding($false)
        [System.IO.File]::WriteAllText($Ruta, $Contenido + [Environment]::NewLine, $Utf8SinBom)
    }
}

# -- Carpetas ------------------------------------------------------------------
New-Item -ItemType Directory -Force -Path "$BasePath/dto"      | Out-Null
New-Item -ItemType Directory -Force -Path "$BasePath/entities" | Out-Null
New-Item -ItemType Directory -Force -Path "$BasePath/mapper"   | Out-Null

# -- Entity --------------------------------------------------------------------
@"
package $Package.entities;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "$NombreTabla")
public class ${NombrePascal}Entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id${NombrePascal};

    // TODO: agregar campos

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;
}
"@ | Save-Archivo "$BasePath/entities/${NombrePascal}Entity.java"

# -- CreateDTO (entrada, sin id) -----------------------------------------------
@"
package $Package.dto;

import lombok.*;

@Data
public class Create${NombrePascal}DTO {

    // TODO: agregar campos
}
"@ | Save-Archivo "$BasePath/dto/Create${NombrePascal}DTO.java"

# -- UpdateDTO (entrada, sin id: el id llega en la URL) ------------------------
@"
package $Package.dto;

import lombok.*;

@Data
public class Update${NombrePascal}DTO {

    // TODO: agregar campos
}
"@ | Save-Archivo "$BasePath/dto/Update${NombrePascal}DTO.java"

# -- ResponseDTO (salida) ------------------------------------------------------
@"
package $Package.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Response${NombrePascal}DTO {

    private Long id${NombrePascal};

    // TODO: agregar campos (nunca datos sensibles)
}
"@ | Save-Archivo "$BasePath/dto/Response${NombrePascal}DTO.java"

# -- Mapper --------------------------------------------------------------------
@"
package $Package.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import $Package.dto.Create${NombrePascal}DTO;
import $Package.dto.Response${NombrePascal}DTO;
import $Package.dto.Update${NombrePascal}DTO;
import $Package.entities.${NombrePascal}Entity;

@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ${NombrePascal}Mapper {

    Response${NombrePascal}DTO toResponseDTO(${NombrePascal}Entity ${NombreCamel}Entity);
    ${NombrePascal}Entity toEntity(Create${NombrePascal}DTO ${NombreCamel}DTO);
    void updateEntityFromDTO(Update${NombrePascal}DTO ${NombreCamel}DTO, @MappingTarget ${NombrePascal}Entity ${NombreCamel}Entity);
}
"@ | Save-Archivo "$BasePath/mapper/${NombrePascal}Mapper.java"

# -- Repository ----------------------------------------------------------------
@"
package $Package;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import $Package.entities.${NombrePascal}Entity;

@Repository
public interface ${NombrePascal}Repository extends JpaRepository<${NombrePascal}Entity, Long> {

    // TODO: agregar queries personalizadas
}
"@ | Save-Archivo "$BasePath/${NombrePascal}Repository.java"

# -- Service -------------------------------------------------------------------
@"
package $Package;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import $Package.dto.Create${NombrePascal}DTO;
import $Package.dto.Response${NombrePascal}DTO;
import $Package.dto.Update${NombrePascal}DTO;
import $Package.entities.${NombrePascal}Entity;
import $Package.mapper.${NombrePascal}Mapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ${NombrePascal}Service {

    private final ${NombrePascal}Repository ${NombreCamel}Repository;
    private final ${NombrePascal}Mapper ${NombreCamel}Mapper;

    @Transactional
    public Response${NombrePascal}DTO create(Create${NombrePascal}DTO dto) {
        ${NombrePascal}Entity entity = ${NombreCamel}Repository.save(${NombreCamel}Mapper.toEntity(dto));
        return ${NombreCamel}Mapper.toResponseDTO(entity);
    }

    @Transactional(readOnly = true)
    public List<Response${NombrePascal}DTO> findAll() {
        return ${NombreCamel}Repository.findAll()
                .stream()
                .map(${NombreCamel}Mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Response${NombrePascal}DTO findById(Long id) {
        ${NombrePascal}Entity entity = ${NombreCamel}Repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("$NombrePascal no encontrado"));
        return ${NombreCamel}Mapper.toResponseDTO(entity);
    }

    @Transactional
    public Response${NombrePascal}DTO update(Long id, Update${NombrePascal}DTO dto) {
        ${NombrePascal}Entity entity = ${NombreCamel}Repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("$NombrePascal no encontrado"));
        ${NombreCamel}Mapper.updateEntityFromDTO(dto, entity);
        return ${NombreCamel}Mapper.toResponseDTO(${NombreCamel}Repository.save(entity));
    }
}
"@ | Save-Archivo "$BasePath/${NombrePascal}Service.java"

# -- Controller ----------------------------------------------------------------
@"
package $Package;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import $Package.dto.Create${NombrePascal}DTO;
import $Package.dto.Response${NombrePascal}DTO;
import $Package.dto.Update${NombrePascal}DTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/$NombreLower")
@RequiredArgsConstructor
public class ${NombrePascal}Controller {

    private final ${NombrePascal}Service ${NombreCamel}Service;

    @GetMapping
    public ResponseEntity<List<Response${NombrePascal}DTO>> findAll() {
        return ResponseEntity.ok(${NombreCamel}Service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Response${NombrePascal}DTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(${NombreCamel}Service.findById(id));
    }

    @PostMapping
    public ResponseEntity<Response${NombrePascal}DTO> create(@Valid @RequestBody Create${NombrePascal}DTO dto) {
        return ResponseEntity.ok(${NombreCamel}Service.create(dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Response${NombrePascal}DTO> update(@PathVariable Long id, @Valid @RequestBody Update${NombrePascal}DTO dto) {
        return ResponseEntity.ok(${NombreCamel}Service.update(id, dto));
    }
}
"@ | Save-Archivo "$BasePath/${NombrePascal}Controller.java"

Write-Host ""
Write-Host "Modulo '$NombrePascal' creado en: $BasePath" -ForegroundColor Cyan
Write-Host ""
Write-Host "  entities/${NombrePascal}Entity.java" -ForegroundColor Green
Write-Host "  dto/Create${NombrePascal}DTO.java" -ForegroundColor Green
Write-Host "  dto/Update${NombrePascal}DTO.java" -ForegroundColor Green
Write-Host "  dto/Response${NombrePascal}DTO.java" -ForegroundColor Green
Write-Host "  mapper/${NombrePascal}Mapper.java" -ForegroundColor Green
Write-Host "  ${NombrePascal}Repository.java" -ForegroundColor Green
Write-Host "  ${NombrePascal}Service.java" -ForegroundColor Green
Write-Host "  ${NombrePascal}Controller.java" -ForegroundColor Green
Write-Host ""
Write-Host "Recuerda agregar los campos en Entity y DTOs, y registrar el modulo si es necesario." -ForegroundColor Yellow
