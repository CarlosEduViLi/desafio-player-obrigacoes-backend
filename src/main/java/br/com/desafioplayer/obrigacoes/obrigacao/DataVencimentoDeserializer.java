package br.com.desafioplayer.obrigacoes.obrigacao;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** Restringe apenas o vencimento a uma data de calendário textual, sem coerções. */
public class DataVencimentoDeserializer extends ValueDeserializer<LocalDate> {

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext contexto) {
        if (parser.hasToken(JsonToken.VALUE_STRING)) {
            String texto = parser.getString();
            if (texto.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                try {
                    LocalDate data = LocalDate.parse(texto);
                    if (data.getYear() >= 1000) return data;
                } catch (DateTimeParseException erro) {
                    // Dias inexistentes também são recusados, sem ajuste automático.
                }
            }
        }
        return contexto.reportInputMismatch(LocalDate.class,
                "Informe uma data de vencimento válida no formato yyyy-MM-dd, entre os anos 1000 e 9999.");
    }
}
