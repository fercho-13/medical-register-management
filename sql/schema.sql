CREATE DATABASE IF NOT EXISTS lalcec_db DEFAULT CHARACTER SET utf8mb4;
USE lalcec_db;

CREATE TABLE obras_sociales (
    id_obrasocial INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE personas (
    id_persona INT AUTO_INCREMENT PRIMARY KEY,
    dni VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    fecha_nacimiento DATE,
    sexo CHAR(1),
    direccion VARCHAR(200),
    telefono VARCHAR(50),
    INDEX idx_personas_dni (dni),
    INDEX idx_personas_apellido (apellido)
) ENGINE=InnoDB;

CREATE TABLE pacientes (
    id_paciente INT PRIMARY KEY,
    fk_obrasocial INT NULL,
    numero_afiliado VARCHAR(50),
    numero_hc VARCHAR(20),
    nacionalidad VARCHAR(50),
    religion VARCHAR(50),
    estado_civil VARCHAR(50),
    allegado_nombre VARCHAR(100),
    allegado_domicilio VARCHAR(200),
    allegado_telefono VARCHAR(50),
    antecedentes_clinicos TEXT,
    CONSTRAINT fk_pacientes_persona FOREIGN KEY (id_paciente) REFERENCES personas(id_persona) ON DELETE CASCADE,
    CONSTRAINT fk_pacientes_obrasocial FOREIGN KEY (fk_obrasocial) REFERENCES obras_sociales(id_obrasocial) ON DELETE SET NULL,
    INDEX idx_pacientes_hc (numero_hc)
) ENGINE=InnoDB;

CREATE TABLE medicos (
    id_medico INT PRIMARY KEY,
    matricula VARCHAR(50) NOT NULL,
    CONSTRAINT fk_medicos_persona FOREIGN KEY (id_medico) REFERENCES personas(id_persona) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE especialidades (
    id_especialidad INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE medico_especialidad (
    id_medico_esp INT AUTO_INCREMENT PRIMARY KEY,
    fk_medico INT NOT NULL,
    fk_especialidad INT NOT NULL,
    CONSTRAINT fk_med_esp_medico FOREIGN KEY (fk_medico) REFERENCES medicos(id_medico) ON DELETE CASCADE,
    CONSTRAINT fk_med_esp_especialidad FOREIGN KEY (fk_especialidad) REFERENCES especialidades(id_especialidad) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE antecedentes_ginecologicos (
    id_antecedente_gin INT AUTO_INCREMENT PRIMARY KEY,
    fk_paciente INT NOT NULL UNIQUE,
    menarca_edad INT,
    menopausia_edad INT,
    fecha_ultima_menstruacion DATE,
    inicio_relaciones_sexuales_edad INT,
    cantidad_embarazos INT DEFAULT 0,
    cantidad_partos INT DEFAULT 0,
    cantidad_abortos INT DEFAULT 0,
    uso_anticonceptivos TINYINT(1) DEFAULT 0,
    metodo_anticonceptivo VARCHAR(100),
    medicacion_hormonal TINYINT(1) DEFAULT 0,
    medicacion_hormonal_detalle VARCHAR(150),
    electrocoagulacion_cuello TINYINT(1) DEFAULT 0,
    electrocoagulacion_cuantas INT DEFAULT 0,
    ultima_coagulacion DATE,
    otras_coagulaciones VARCHAR(150),
    antecedentes_familiares TEXT,
    antecedentes_personales TEXT,
    CONSTRAINT fk_ant_gin_paciente FOREIGN KEY (fk_paciente) REFERENCES pacientes(id_paciente) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE consultas (
    id_consulta INT AUTO_INCREMENT PRIMARY KEY,
    fk_paciente INT NOT NULL,
    fk_medico_esp INT NOT NULL,
    fecha_hora DATETIME NOT NULL,
    motivo VARCHAR(200),
    observaciones TEXT,
    CONSTRAINT fk_consultas_paciente FOREIGN KEY (fk_paciente) REFERENCES pacientes(id_paciente) ON DELETE CASCADE,
    CONSTRAINT fk_consultas_medico_esp FOREIGN KEY (fk_medico_esp) REFERENCES medico_especialidad(id_medico_esp),
    INDEX idx_consultas_paciente (fk_paciente),
    INDEX idx_consultas_fecha (fecha_hora)
) ENGINE=InnoDB;

CREATE TABLE consultas_ginecologia (
    id_consulta_gin INT PRIMARY KEY,
    dolor_bajo_vientre TINYINT(1) DEFAULT 0,
    flujo TINYINT(1) DEFAULT 0,
    prurito TINYINT(1) DEFAULT 0,
    sinusorragia TINYINT(1) DEFAULT 0,
    algopaurenia TINYINT(1) DEFAULT 0,
    metrorragia TINYINT(1) DEFAULT 0,
    prolapso TINYINT(1) DEFAULT 0,
    amenorrea TINYINT(1) DEFAULT 0,
    tension_premenstrual TINYINT(1) DEFAULT 0,
    incontinencia_orina TINYINT(1) DEFAULT 0,
    lumbalgia TINYINT(1) DEFAULT 0,
    esteril TINYINT(1) DEFAULT 0,
    patologia_mamaria TINYINT(1) DEFAULT 0,
    alteracion_ciclo TINYINT(1) DEFAULT 0,
    tumor_abdominal TINYINT(1) DEFAULT 0,
    tumor_mamario TINYINT(1) DEFAULT 0,
    papanicolau_resultado VARCHAR(20),
    papanicolau_fecha DATE,
    examen_flujo_bacterial VARCHAR(50),
    trichomonas TINYINT(1) DEFAULT 0,
    monilias TINYINT(1) DEFAULT 0,
    diagnostico TEXT,
    plan_tratamiento TEXT,
    imagen_colposcopica TEXT,
    schiller VARCHAR(100),
    examen_mamario_inspeccion TEXT,
    examen_mamario_palpacion TEXT,
    derrame_pezon TINYINT(1) DEFAULT 0,
    adenopatias TEXT,
    CONSTRAINT fk_gin_consulta FOREIGN KEY (id_consulta_gin) REFERENCES consultas(id_consulta) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Datos de referencia
INSERT INTO especialidades (nombre) VALUES
  ('Clínica General'), ('Ginecología'), ('Patología Cervical'), ('Mastología');

-- =====================================================================
-- DERMATOLOGÍA, NUTRICIÓN Y MEDICINA GENERAL (propuesta aprobada 2026-12-23)
--
-- Reglas del diseño:
--  * Las consultas nuevas siguen el patrón de consultas_ginecologia: la fila general va en
--    "consultas" y el detalle en una tabla hija con clave primaria compartida (1 a 1).
--  * Los antecedentes van en tablas aparte, una sola fila por paciente (fk_paciente UNIQUE).
--  * La edad NO se guarda: se calcula con personas.fecha_nacimiento y la fecha de la consulta.
--  * El IMC NO se guarda: se calcula como peso / (talla en metros)^2.
--  * Dermatología no tiene tabla de antecedentes propia.
-- Nota: este bloque no tiene IF NOT EXISTS (igual que el resto del archivo); para una base
-- que ya existe hay que aplicarlo una sola vez.
-- =====================================================================

-- Correo del paciente (lo pide la anamnesis alimentaria)
ALTER TABLE personas ADD COLUMN email VARCHAR(100) NULL;

-- ---------- Antecedentes (una fila por paciente) ----------

-- Compartida por medicina general y nutrición
CREATE TABLE antecedentes_generales (
    id_antecedente_gen INT AUTO_INCREMENT PRIMARY KEY,
    fk_paciente INT NOT NULL UNIQUE,
    antecedentes_personales TEXT,
    medicacion_habitual TEXT,
    cirugias TEXT,
    alergias TEXT,
    tabaco VARCHAR(100),
    alcohol VARCHAR(100),
    otros_toxicos VARCHAR(255),
    actividad_fisica VARCHAR(255),
    vacunacion VARCHAR(255),
    fam_diabetes TINYINT(1) DEFAULT 0,
    fam_hipertension TINYINT(1) DEFAULT 0,
    fam_acv TINYINT(1) DEFAULT 0,
    fam_dislipidemia TINYINT(1) DEFAULT 0,
    fam_cardiovascular TINYINT(1) DEFAULT 0,
    fam_cancer TINYINT(1) DEFAULT 0,
    antecedentes_familiares TEXT,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ant_gen_paciente FOREIGN KEY (fk_paciente) REFERENCES pacientes(id_paciente) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Hábitos y contexto social (medicina general y nutrición)
CREATE TABLE antecedentes_estilo_vida (
    id_antecedente_estilo INT AUTO_INCREMENT PRIMARY KEY,
    fk_paciente INT NOT NULL UNIQUE,
    alimentacion TEXT,
    sueno VARCHAR(255),
    cepillado_dientes VARCHAR(100),
    educacion VARCHAR(100),
    ocupacion VARCHAR(100),
    familiograma_vivienda TEXT,
    vida_social VARCHAR(255),
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ant_estilo_paciente FOREIGN KEY (fk_paciente) REFERENCES pacientes(id_paciente) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- Consultas (detalle 1 a 1 con "consultas") ----------

-- Nombre, apellido y edad salen de personas; observaciones es consultas.observaciones.
CREATE TABLE consultas_dermatologia (
    id_consulta_derm INT PRIMARY KEY,
    diagnostico TEXT,
    tratamiento TEXT,
    CONSTRAINT fk_derm_consulta FOREIGN KEY (id_consulta_derm) REFERENCES consultas(id_consulta) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Basada en la "Anamnesis alimentaria". Fecha y hora de ingreso = consultas.fecha_hora.
CREATE TABLE consultas_nutricion (
    id_consulta_nutri INT PRIMARY KEY,
    peso_actual DECIMAL(5,2),
    peso_habitual DECIMAL(5,2),
    peso_ideal DECIMAL(5,2),
    talla DECIMAL(4,1),
    contorno_muneca DECIMAL(4,1),
    sintomas_gastrointestinales TEXT,
    recordatorio_24h TEXT,
    diagnostico TEXT,
    indicaciones TEXT,
    CONSTRAINT fk_nutri_consulta FOREIGN KEY (id_consulta_nutri) REFERENCES consultas(id_consulta) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Basada en el examen físico general de la historia clínica de medicina general.
CREATE TABLE consultas_medicina_general (
    id_consulta_mg INT PRIMARY KEY,
    peso DECIMAL(5,2),
    talla DECIMAL(4,1),
    ta_sistolica SMALLINT,
    ta_diastolica SMALLINT,
    piel_mucosas VARCHAR(255),
    agudeza_visual VARCHAR(255),
    denticion VARCHAR(255),
    adenopatias VARCHAR(255),
    torax VARCHAR(255),
    respiratorio VARCHAR(255),
    cardiovascular VARCHAR(255),
    abdomen VARCHAR(255),
    diagnostico TEXT,
    tratamiento TEXT,
    CONSTRAINT fk_mg_consulta FOREIGN KEY (id_consulta_mg) REFERENCES consultas(id_consulta) ON DELETE CASCADE
) ENGINE=InnoDB;
