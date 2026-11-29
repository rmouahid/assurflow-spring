<%-- Message flash posé par BaseServlet.flash(), affiché une seule fois. --%>
<c:if test="${not empty requestScope.flash}">
    <div class="alert alert-${fn:escapeXml(requestScope.flash.type)} alert-dismissible fade show" role="alert">
        <c:out value="${requestScope.flash.message}"/>
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Fermer"></button>
    </div>
</c:if>
