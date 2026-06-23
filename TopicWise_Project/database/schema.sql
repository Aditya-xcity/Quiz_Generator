-- TopicWise Database Initial Schema

CREATE DATABASE IF NOT EXISTS topicwise;
USE topicwise;

-- Table to store User Information
CREATE TABLE IF NOT EXISTS Users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Table to store Quiz Topics (Categories)
CREATE TABLE IF NOT EXISTS Topics (
    topic_id INT AUTO_INCREMENT PRIMARY KEY,
    topic_name VARCHAR(100) NOT NULL UNIQUE,
    api_category_id INT -- Mapping to OpenTDB category ID
);

-- Insert Default Topics mapping to OpenTDB API categories
INSERT IGNORE INTO Topics (topic_name, api_category_id) VALUES 
('General Knowledge', 9),
('Entertainment: Books', 10),
('Entertainment: Film', 11),
('Science: Computers', 18),
('Science & Nature', 17),
('Geography', 22),
('History', 23);

-- Table to track Quiz Performance History
CREATE TABLE IF NOT EXISTS QuizHistory (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    topic_id INT,
    score INT NOT NULL,
    total_questions INT NOT NULL,
    attempt_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES Users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (topic_id) REFERENCES Topics(topic_id) ON DELETE CASCADE
);

-- Table to optionally cache questions fetched from API
CREATE TABLE IF NOT EXISTS Questions (
    question_id INT AUTO_INCREMENT PRIMARY KEY,
    topic_id INT,
    question_text TEXT NOT NULL,
    correct_answer VARCHAR(255) NOT NULL,
    incorrect_answer_1 VARCHAR(255),
    incorrect_answer_2 VARCHAR(255),
    incorrect_answer_3 VARCHAR(255),
    difficulty ENUM('easy', 'medium', 'hard') DEFAULT 'easy',
    FOREIGN KEY (topic_id) REFERENCES Topics(topic_id) ON DELETE CASCADE
);
