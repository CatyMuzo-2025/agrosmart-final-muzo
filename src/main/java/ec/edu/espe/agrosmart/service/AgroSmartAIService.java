package ec.edu.espe.agrosmart.service;

import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

@AiService
public interface AgroSmartAIService {

    @UserMessage("""
            Regala flores que emocionan y convierten cualquier momento en un recuerdo inolvidable. \
            {{flores}} dirigido a {{personas especiales}}.""")
    String generarPublicidad(@V("flores") String producto,
                             @V("personas especiales") String audiencia);
}
