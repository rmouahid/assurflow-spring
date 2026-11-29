<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Utilisateurs"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Liste des utilisateurs (UtilisateursServlet). ${page} : la Page d'utilisateurs ;
    ${valeurs.q|role|actif} : filtres saisis ; ${filtresUrl} : filtres déjà encodés pour la pagination.
--%>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Utilisateurs</h1>
    <a class="btn btn-primary" href="${ctx}/admin/utilisateurs/nouveau">Nouveau compte</a>
</div>

<form method="get" action="${ctx}/admin/utilisateurs" class="card card-body mb-4">
    <div class="row g-3 align-items-end">
        <div class="col-lg-6">
            <label for="q" class="form-label">Recherche</label>
            <input type="search" id="q" name="q" class="form-control" value="${fn:escapeXml(valeurs.q)}"
                   placeholder="Nom, prénom ou e-mail">
        </div>
        <div class="col-sm-6 col-lg-3">
            <label for="role" class="form-label">Rôle</label>
            <select id="role" name="role" class="form-select">
                <option value="">Tous</option>
                <c:forEach var="r" items="${roles}">
                    <option value="${r}" ${valeurs.role == r.name() ? 'selected' : ''}>
                        <c:choose>
                            <c:when test="${r == 'ADMIN'}">Administrateur</c:when>
                            <c:when test="${r == 'AGENT'}">Agent</c:when>
                            <c:otherwise>Client</c:otherwise>
                        </c:choose>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="col-sm-6 col-lg-3">
            <label for="actif" class="form-label">État</label>
            <select id="actif" name="actif" class="form-select">
                <option value="">Tous</option>
                <option value="true" ${valeurs.actif == 'true' ? 'selected' : ''}>Actif</option>
                <option value="false" ${valeurs.actif == 'false' ? 'selected' : ''}>Désactivé</option>
            </select>
        </div>
    </div>
    <div class="d-flex gap-2 mt-3">
        <button type="submit" class="btn btn-primary">Rechercher</button>
        <a class="btn btn-outline-secondary" href="${ctx}/admin/utilisateurs">Effacer les filtres</a>
    </div>
</form>

<c:choose>
    <c:when test="${empty page.elements}">
        <p>Aucun utilisateur ne correspond à la recherche.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                    <tr>
                        <th scope="col">Nom</th>
                        <th scope="col">E-mail</th>
                        <th scope="col">Rôle</th>
                        <th scope="col">État</th>
                        <th scope="col">Créé le</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="u" items="${page.elements}">
                        <tr>
                            <td><a href="${ctx}/admin/utilisateurs/${u.id}"><c:out value="${u.nom} ${u.prenom}"/></a></td>
                            <td><c:out value="${u.email}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${u.role == 'ADMIN'}">Administrateur</c:when>
                                    <c:when test="${u.role == 'AGENT'}">Agent</c:when>
                                    <c:otherwise>Client</c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${u.actif}"><span class="badge text-bg-success">actif</span></c:when>
                                    <c:otherwise><span class="badge text-bg-secondary">désactivé</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-nowrap">${u.dateCreation.format(formatDate)}</td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<c:set var="baseUrl" value="${ctx}/admin/utilisateurs${filtresUrl}"/>
<%@ include file="/WEB-INF/views/common/_pagination.jsp" %>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
