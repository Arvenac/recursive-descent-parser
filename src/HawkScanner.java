import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class HawkScanner implements TokenStream {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("program", TokenType.PROGRAM);
        KEYWORDS.put("begin", TokenType.BEGIN);
        KEYWORDS.put("end", TokenType.END);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("then", TokenType.THEN);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("loop", TokenType.LOOP);
        KEYWORDS.put("input", TokenType.INPUT);
        KEYWORDS.put("output", TokenType.OUTPUT);
        KEYWORDS.put("int", TokenType.INT);
        KEYWORDS.put("float", TokenType.FLOAT);
        KEYWORDS.put("double", TokenType.DOUBLE);
    }

    private final String source;
    private final List<Token> tokens = new ArrayList<>();

    private int start = 0;
    private int current = 0;
    private int tokenIndex = 0;
    private int line = 1;
    private int column = 1;
    private int tokenLine = 1;
    private int tokenColumn = 1;

    HawkScanner(String source) {
        this.source = source;
        scanTokens();
    }

    @Override
    public Token peek() {
        return tokens.get(tokenIndex);
    }

    @Override
    public Token advance() {
        if (!isAtEnd()) {
            return tokens.get(tokenIndex++);
        }
        return tokens.get(tokenIndex);
    }

    @Override
    public boolean isAtEnd() {
        return tokens.get(tokenIndex).type() == TokenType.EOF;
    }

    private void scanTokens() {
        while (!isSourceExhausted()) {
            start = current;
            tokenLine = line;
            tokenColumn = column;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", line, column));
    }

    private void scanToken() {
        char c = advanceChar();
        switch (c) {
            case '(' -> addToken(TokenType.LPAREN);
            case ')' -> addToken(TokenType.RPAREN);
            case '+' -> addToken(TokenType.PLUS);
            case '-' -> addToken(TokenType.MINUS);
            case '*' -> addToken(TokenType.STAR);
            case '/' -> addToken(TokenType.SLASH);
            case ';' -> addToken(TokenType.SEMICOLON);
            case ',' -> addToken(TokenType.COMMA);
            case ':' -> addToken(match('=') ? TokenType.ASSIGN : TokenType.COLON);
            case '=' -> addToken(TokenType.EQUAL);
            case '>' -> addToken(TokenType.GREATER);
            case '<' -> {
                if (match('>')) {
                    addToken(TokenType.NOT_EQUAL);
                } else {
                    addToken(TokenType.LESS);
                }
            }
            case ' ', '\t', '\r' -> {
                // skip whitespace
            }
            case '\n' -> {
                line++;
                column = 1;
            }
            default -> {
                if (isDigit(c)) {
                    number();
                } else if (isAlpha(c) || c == '_') {
                    identifier();
                } else {
                    throw scanError("Illegal symbol '" + c + "'");
                }
            }
        }
    }

    private void identifier() {
        while (isAlphaNumeric(peekChar()) || peekChar() == '_') {
            advanceChar();
        }

        String text = source.substring(start, current);
        TokenType type = KEYWORDS.get(text);
        if (type == null) {
            addToken(TokenType.ID);
        } else {
            addToken(type);
        }
    }

    private void number() {
        int digitsBefore = 1; // first digit already consumed
        int digitsAfter = 0;
        while (isDigit(peekChar())) {
            advanceChar();
            digitsBefore++;
        }

        boolean hasDecimal = false;
        if (peekChar() == '.') {
            hasDecimal = true;
            advanceChar();
            if (!isDigit(peekChar())) {
                throw scanError("Illegal number: digits required after decimal point");
            }
            while (isDigit(peekChar())) {
                advanceChar();
                digitsAfter++;
            }
        }

        int totalDigits = digitsBefore + digitsAfter;
        if (!hasDecimal && digitsBefore > 10) {
            throw scanError("Illegal number: integers may not exceed 10 digits");
        }
        if (hasDecimal && totalDigits > 10) {
            throw scanError("Illegal number: floating point literal exceeds 10 digits in total");
        }

        addToken(TokenType.NUM);
    }

    private boolean match(char expected) {
        if (isSourceExhausted()) {
            return false;
        }
        if (source.charAt(current) != expected) {
            return false;
        }
        advanceChar();
        return true;
    }

    private char peekChar() {
        if (isSourceExhausted()) {
            return '\0';
        }
        return source.charAt(current);
    }

    private boolean isSourceExhausted() {
        return current >= source.length();
    }

    private char advanceChar() {
        char c = source.charAt(current++);
        column++;
        return c;
    }

    private void addToken(TokenType type) {
        String lexeme = source.substring(start, current);
        tokens.add(new Token(type, lexeme, tokenLine, tokenColumn));
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }

    private RuntimeException scanError(String message) {
        return new ScanException(message + " at line " + tokenLine + ", column " + tokenColumn);
    }
}

final class ScanException extends RuntimeException {
    ScanException(String message) {
        super(message);
    }
}
