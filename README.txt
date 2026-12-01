JAVA-P053 – Petty Cash Audit Manager
=====================================

Files:
- PettyCashAuditManager.java : menu / console entry point
- CashService.java           : business rules, JDBC, reports
- DBConnection.java          : JDBC connection settings
- LedgerEntry.java           : ledger model
- InsufficientCashException.java : custom exception
- schema.sql                : MySQL setup

Setup:
1. Install MySQL and create/run schema.sql.
2. Change USER and PASSWORD in DBConnection.java to your MySQL credentials.
3. Download MySQL Connector/J (JDBC driver) and add it to your Java project.
   In an IDE, add the Connector/J jar as a library.
4. Compile/run the Java files with the connector jar on the classpath.
   Example (Unix/macOS, replace jar filename as appropriate):
   javac -cp ".:mysql-connector-j-8.x.x.jar" *.java
   java -cp ".:mysql-connector-j-8.x.x.jar" PettyCashAuditManager

Note:
This is a student demonstration version. The correction/reporting rules are simplified;
test thoroughly and extend the schema and reporting logic before real use.
