<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Clients"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Recherche des clients, agent et admin (AgentClientController).
    ${page} : la Page de clients ; ${q} : texte saisi ; ${filtresUrl} : « ?q=… » déjà encodé,
    pour la pagination ; ${formatDate} : format des dates.
--%>
<h1 class="h3 mb-4">Clients</h1>

<form method="get" action="${ctx}/agent/clients" class="card card-body mb-4">
    <div class="row g-3 align-items-end">
        <div class="col-lg-8">
            <label for="q" class="form-label">Recherche</label>
            <input type="search" id="q" name="q" class="form-control" value="${fn:escapeXml(q)}"
                   placeholder="N° client, nom, prénom ou e-mail">
        </div>
        <div class="col-lg-4 d-flex gap-2">
            <button type="submit" class="btn btn-primary">Rechercher</button>
            <a class="btn btn-outline-secondary" href="${ctx}/agent/clients">Effacer</a>
        </div>
    </div>
</form>

<c:choose>
    <c:when test="${empty page.elements}">
        <p>Aucun client ne correspond à la recherche.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Numéro</th>
                    <th scope="col">Nom</th>
                    <th scope="col">E-mail</th>
                    <th scope="col">Ville</th>
                    <th scope="col">Inscrit le</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="client" items="${page.elements}">
                    <tr>
                        <td><a href="${ctx}/agent/clients/${client.id}"><c:out value="${client.numeroClient}"/></a></td>
                        <td><c:out value="${client.utilisateur.nom} ${client.utilisateur.prenom}"/></td>
                        <td><c:out value="${client.utilisateur.email}"/></td>
                        <td><c:out value="${client.ville}"/></td>
                        <td class="text-nowrap">${client.utilisateur.dateCreation.format(formatDate)}</td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<c:set var="baseUrl" value="${ctx}/agent/clients${filtresUrl}"/>
<%@ include file="/WEB-INF/views/common/_pagination.jsp" %>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
