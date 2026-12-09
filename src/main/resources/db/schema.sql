CREATE DATABASE IF NOT EXISTS resume_assistant
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE resume_assistant;

CREATE TABLE IF NOT EXISTS resumes (
    id INT PRIMARY KEY AUTO_INCREMENT,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(10) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vacancies (
    id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NULL,
    content MEDIUMTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS analyses (
    id INT PRIMARY KEY AUTO_INCREMENT,
    resume_id INT NOT NULL,
    vacancy_id INT NULL,
    summary TEXT NULL,
    match_percent TINYINT UNSIGNED NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_analyses_resume FOREIGN KEY (resume_id) REFERENCES resumes(id),
    CONSTRAINT fk_analyses_vacancy FOREIGN KEY (vacancy_id) REFERENCES vacancies(id),
    CONSTRAINT chk_match_percent CHECK (match_percent IS NULL OR match_percent <= 100)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vacancy_requirements (
    id INT PRIMARY KEY AUTO_INCREMENT,
    analysis_id INT NOT NULL,
    requirement_text VARCHAR(500) NOT NULL,
    is_confirmed BOOLEAN NOT NULL,
    resume_evidence VARCHAR(1000) NULL,
    CONSTRAINT fk_requirements_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_versions (
    id INT PRIMARY KEY AUTO_INCREMENT,
    resume_id INT NOT NULL,
    analysis_id INT NOT NULL,
    version_number INT NOT NULL,
    content MEDIUMTEXT NOT NULL,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_versions_resume FOREIGN KEY (resume_id) REFERENCES resumes(id),
    CONSTRAINT fk_versions_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(id),
    CONSTRAINT uq_resume_version UNIQUE (resume_id, version_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_questions (
    id INT PRIMARY KEY AUTO_INCREMENT,
    analysis_id INT NOT NULL,
    question_number TINYINT UNSIGNED NOT NULL,
    question_text TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_questions_analysis FOREIGN KEY (analysis_id) REFERENCES analyses(id),
    CONSTRAINT uq_analysis_question UNIQUE (analysis_id, question_number),
    CONSTRAINT chk_question_number CHECK (question_number BETWEEN 1 AND 5)
) ENGINE=InnoDB;
