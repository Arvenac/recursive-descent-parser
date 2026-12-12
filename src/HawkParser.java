// HawkParser.java
import java.util.LinkedHashMap;
import java.util.Map;

final class HawkParser {
    private final TokenStream tokens;
    private final Map<String, Token> symbolTable = new LinkedHashMap<>();

    HawkParser(TokenStream tokens) {
        this.tokens = tokens;
    }

    void parseProgram() {
        consume(TokenType.PROGRAM, "Expected 'program' at start of program");

        if (tokens.peek().type() == TokenType.BEGIN) {
            consume(TokenType.BEGIN, "Expected 'begin'");
            parseStatementSection();
        } else if (tokens.peek().type() == TokenType.ID) {
            parseDeclarationSection();
            consume(TokenType.BEGIN, "Expected 'begin' after declarations");
            parseStatementSection();
        } else {
            throw error(tokens.peek(), "Expected 'begin' or declaration section after 'program'");
        }

        consume(TokenType.END, "Expected 'end'");
        consume(TokenType.SEMICOLON, "Expected ';' after 'end'");
        consume(TokenType.EOF, "Expected end of file after program");
    }

    private void parseDeclarationSection() {
        requireToken(TokenType.ID, "Declaration section must start with an identifier");
        emitRule("DECL_SEC");
        parseDeclaration();
        if (tokens.peek().type() == TokenType.ID) {
            parseDeclarationSection();
        }
    }

    private void parseDeclaration() {
        emitRule("DECL");
        parseIdentifierList(true);
        consume(TokenType.COLON, "Expected ':' after identifier list");
        parseType();
        consume(TokenType.SEMICOLON, "Expected ';' after declaration");
    }

    private void parseIdentifierList(boolean isDeclaration) {
        emitRule("ID_LIST");
        Token identifier = consume(TokenType.ID, "Expected identifier");
        if (isDeclaration) {
            declareIdentifier(identifier);
        } else {
            ensureIdentifierDeclared(identifier);
        }

        if (match(TokenType.COMMA)) {
            parseIdentifierList(isDeclaration);
        }
    }

    private void parseStatementSection() {
        if (!isStatementStart(tokens.peek().type())) {
            throw error(tokens.peek(), "Statement section must contain at least one statement");
        }
        emitRule("STMT_SEC");
        parseStatement();
        if (isStatementStart(tokens.peek().type())) {
            parseStatementSection();
        }
    }

    private void parseStatement() {
        emitRule("STMT");
        TokenType current = tokens.peek().type();
        switch (current) {
            case ID -> parseAssignStatement();
            case IF -> parseIfStatement();
            case WHILE -> parseWhileStatement();
            case INPUT -> parseInputStatement();
            case OUTPUT -> parseOutputStatement();
            default -> throw error(tokens.peek(), "Unexpected token while parsing statement");
        }
    }

    private void parseAssignStatement() {
        emitRule("ASSIGN");
        Token identifier = consume(TokenType.ID, "Expected identifier at start of assignment");
        ensureIdentifierDeclared(identifier);
        consume(TokenType.ASSIGN, "Expected ':=' in assignment");
        parseExpression();
        consume(TokenType.SEMICOLON, "Expected ';' after assignment");
    }

    private void parseIfStatement() {
        emitRule("IF_STMT");
        consume(TokenType.IF, "Expected 'if'");
        parseComparison();
        consume(TokenType.THEN, "Expected 'then'");
        parseStatementSection();
        if (match(TokenType.ELSE)) {
            parseStatementSection();
        }
        consume(TokenType.END, "Expected 'end'");
        consume(TokenType.IF, "Expected 'if' after 'end'");
        consume(TokenType.SEMICOLON, "Expected ';' after 'end if'");
    }

    private void parseWhileStatement() {
        emitRule("WHILE_STMT");
        consume(TokenType.WHILE, "Expected 'while'");
        parseComparison();
        consume(TokenType.LOOP, "Expected 'loop'");
        parseStatementSection();
        consume(TokenType.END, "Expected 'end'");
        consume(TokenType.LOOP, "Expected 'loop' after 'end'");
        consume(TokenType.SEMICOLON, "Expected ';' after 'end loop'");
    }

    private void parseInputStatement() {
        emitRule("INPUT");
        consume(TokenType.INPUT, "Expected 'input'");
        parseIdentifierList(false);
        consume(TokenType.SEMICOLON, "Expected ';' after input statement");
    }

    private void parseOutputStatement() {
        emitRule("OUTPUT");
        consume(TokenType.OUTPUT, "Expected 'output'");
        TokenType next = tokens.peek().type();
        if (next == TokenType.ID) {
            parseIdentifierList(false);
        } else if (next == TokenType.NUM) {
            consume(TokenType.NUM, "Expected number after 'output'");
        } else {
            throw error(tokens.peek(), "Expected identifier list or number after 'output'");
        }
        consume(TokenType.SEMICOLON, "Expected ';' after output statement");
    }

    private void parseExpression() {
        emitRule("EXPR");
        parseFactor();
        if (match(TokenType.PLUS)) {
            parseExpression();
        } else if (match(TokenType.MINUS)) {
            parseExpression();
        }
    }

    private void parseFactor() {
        emitRule("FACTOR");
        parseOperand();
        if (match(TokenType.STAR)) {
            parseFactor();
        } else if (match(TokenType.SLASH)) {
            parseFactor();
        }
    }

    private void parseOperand() {
        emitRule("OPERAND");
        TokenType next = tokens.peek().type();
        switch (next) {
            case NUM -> consume(TokenType.NUM, "Expected number");
            case ID -> {
                Token identifier = consume(TokenType.ID, "Expected identifier");
                ensureIdentifierDeclared(identifier);
            }
            case LPAREN -> {
                consume(TokenType.LPAREN, "Expected '('");
                parseExpression();
                consume(TokenType.RPAREN, "Expected ')'");
            }
            default -> throw error(tokens.peek(), "Invalid operand");
        }
    }

    private void parseComparison() {
        emitRule("COMP");
        consume(TokenType.LPAREN, "Expected '(' to start comparison");
        parseOperand();
        parseComparisonOperator();
        parseOperand();
        consume(TokenType.RPAREN, "Expected ')' to close comparison");
    }

    private void parseComparisonOperator() {
        TokenType type = tokens.peek().type();
        if (type == TokenType.EQUAL || type == TokenType.NOT_EQUAL
                || type == TokenType.GREATER || type == TokenType.LESS) {
            tokens.advance();
        } else {
            throw error(tokens.peek(), "Expected comparison operator");
        }
    }

    private void parseType() {
        TokenType type = tokens.peek().type();
        if (type == TokenType.INT || type == TokenType.FLOAT || type == TokenType.DOUBLE) {
            tokens.advance();
        } else {
            throw error(tokens.peek(), "Expected type specifier");
        }
    }

    private void declareIdentifier(Token token) {
        String name = token.lexeme();
        if (symbolTable.containsKey(name)) {
            throw error(token, "Redeclaration of identifier '" + name + "'");
        }
        symbolTable.put(name, token);
    }

    private void ensureIdentifierDeclared(Token token) {
        String name = token.lexeme();
        if (!symbolTable.containsKey(name)) {
            throw error(token, "Use of undeclared identifier '" + name + "'");
        }
    }

    private boolean isStatementStart(TokenType type) {
        return type == TokenType.ID || type == TokenType.IF || type == TokenType.WHILE
                || type == TokenType.INPUT || type == TokenType.OUTPUT;
    }

    private Token consume(TokenType expected, String message) {
        Token token = tokens.peek();
        if (token.type() != expected) {
            throw error(token, message);
        }
        tokens.advance();
        return token;
    }

    private boolean match(TokenType expected) {
        if (tokens.peek().type() == expected) {
            tokens.advance();
            return true;
        }
        return false;
    }

    private void requireToken(TokenType expected, String message) {
        if (tokens.peek().type() != expected) {
            throw error(tokens.peek(), message);
        }
    }

    private void emitRule(String ruleName) {
        System.out.println(ruleName);
    }

    private ParseException error(Token token, String message) {
        return new ParseException(token, message);
    }
}

// Supporting types for scanner implementation
enum TokenType {
    PROGRAM,
    BEGIN,
    END,
    IF,
    THEN,
    ELSE,
    WHILE,
    LOOP,
    INPUT,
    OUTPUT,
    INT,
    FLOAT,
    DOUBLE,
    ID,
    NUM,
    ASSIGN,
    LESS,
    GREATER,
    EQUAL,
    NOT_EQUAL,
    PLUS,
    MINUS,
    STAR,
    SLASH,
    LPAREN,
    RPAREN,
    SEMICOLON,
    COMMA,
    COLON,
    EOF
}

record Token(TokenType type, String lexeme, int line, int column) { }

interface TokenStream {
    Token peek();
    Token advance();
    boolean isAtEnd();
}

final class ParseException extends RuntimeException {
    ParseException(Token token, String message) {
        super(message + " at line " + token.line() + ", column " + token.column());
    }
}
