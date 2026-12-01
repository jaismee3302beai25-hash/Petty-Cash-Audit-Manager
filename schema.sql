CREATE DATABASE IF NOT EXISTS petty_cash_db;
USE petty_cash_db;

CREATE TABLE IF NOT EXISTS petty_cash_account (
    account_id INT PRIMARY KEY AUTO_INCREMENT,
    account_name VARCHAR(100) NOT NULL,
    balance DECIMAL(12,2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ledger_entry (
    entry_id INT PRIMARY KEY AUTO_INCREMENT,
    account_id INT NOT NULL,
    entry_type VARCHAR(20) NOT NULL,
    entry_date DATE NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    employee VARCHAR(100),
    category VARCHAR(60),
    reference VARCHAR(80),
    description VARCHAR(255),
    correction_of INT NULL,
    CONSTRAINT fk_ledger_account FOREIGN KEY(account_id)
        REFERENCES petty_cash_account(account_id),
    CONSTRAINT fk_correction_original FOREIGN KEY(correction_of)
        REFERENCES ledger_entry(entry_id)
);
