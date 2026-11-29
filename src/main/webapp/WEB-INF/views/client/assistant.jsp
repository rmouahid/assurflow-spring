<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Assistant"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Discussion avec l'assistant (ClientAssistantController). ${messages} : les 50 derniers messages, du plus
    ancien au plus récent ; ${configure} : faux sans clé API ; ${valeurs.question} : question non envoyée
    à réafficher ; ${suggestions} : questions proposées.
    Les textes (questions et réponses du modèle) passent toujours par c:out : aucun HTML venu du
    modèle n'est interprété. Les retours à la ligne sont conservés par la classe .message-ia.
--%>
<div class="row justify-content-center">
    <div class="col-lg-9">
        <h1 class="h3 mb-1">Assistant</h1>
        <p class="text-body-secondary mb-4">
            Posez vos questions sur vos contrats, vos garanties ou vos sinistres. L'assistant consulte
            uniquement vos données ; il ne peut rien modifier.
        </p>

        <c:if test="${not configure}">
            <div class="alert alert-warning" role="status">L'assistant n'est pas configuré.</div>
        </c:if>

        <div id="conversation" class="card mb-3">
            <div class="card-body d-flex flex-column gap-3 conversation-ia">
                <c:choose>
                    <c:when test="${empty messages}">
                        <p class="text-body-secondary mb-0">
                            Aucun message pour l'instant. Choisissez une suggestion ci-dessous ou écrivez votre question.
                        </p>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="message" items="${messages}">
                            <c:set var="estQuestion" value="${message.role == 'UTILISATEUR'}"/>
                            <div class="d-flex ${estQuestion ? 'justify-content-end' : 'justify-content-start'}">
                                <div class="message-ia rounded-3 px-3 py-2 ${estQuestion ? 'bg-primary-subtle' : 'bg-body-tertiary border'}">
                                    <div class="small text-body-secondary mb-1">
                                        ${estQuestion ? 'Vous' : 'Assistant'} ·
                                        <time datetime="${message.dateCreation}">${message.dateCreation.format(formatHorodatage)}</time>
                                    </div>
                                    <div class="message-ia-texte"><c:out value="${message.contenu}"/></div>
                                </div>
                            </div>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>

        <form method="post" action="${ctx}/client/assistant" id="form-assistant" class="mb-3">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
            <label for="question" class="form-label">Votre question</label>
            <textarea id="question" name="question" class="form-control" rows="3" required
                      maxlength="${questionMax}" ${configure ? '' : 'disabled'}><c:out value="${valeurs.question}"/></textarea>
            <div class="d-flex justify-content-between align-items-center mt-2">
                <span class="form-text">${questionMax} caractères au maximum, 20 questions par heure.</span>
                <button type="submit" class="btn btn-primary" ${configure ? '' : 'disabled'}>Envoyer</button>
            </div>
        </form>

        <div class="d-flex flex-wrap gap-2" aria-label="Suggestions de questions">
            <c:forEach var="suggestion" items="${suggestions}">
                <button type="button" class="btn btn-sm btn-outline-secondary" data-suggestion="<c:out value='${suggestion}'/>"
                        ${configure ? '' : 'disabled'}><c:out value="${suggestion}"/></button>
            </c:forEach>
        </div>
    </div>
</div>

<script>
    // Une suggestion préremplit la question ; la conversation s'ouvre sur le dernier message.
    (function () {
        var question = document.getElementById('question');
        document.querySelectorAll('[data-suggestion]').forEach(function (bouton) {
            bouton.addEventListener('click', function () {
                question.value = bouton.getAttribute('data-suggestion');
                question.focus();
            });
        });
        var conversation = document.querySelector('.conversation-ia');
        conversation.scrollTop = conversation.scrollHeight;
        // Un seul envoi à la fois : la réponse du modèle peut prendre quelques secondes.
        document.getElementById('form-assistant').addEventListener('submit', function (e) {
            var bouton = e.target.querySelector('button[type=submit]');
            bouton.disabled = true;
            bouton.textContent = 'Réponse en cours…';
        });
    })();
</script>

<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
