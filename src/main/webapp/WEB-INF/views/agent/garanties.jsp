<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Garanties"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Catalogue des garanties, agent (GarantiesServlet).
    ${garanties} : toutes les garanties, actives ou non, triées par nom.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Garanties</h1>
    <a class="btn btn-primary" href="${ctx}/agent/garanties/nouveau">Nouvelle garantie</a>
</div>

<c:choose>
    <c:when test="${empty garanties}">
        <p>Le catalogue ne contient aucune garantie.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Code</th>
                    <th scope="col">Nom</th>
                    <th scope="col" class="text-end">Plafond</th>
                    <th scope="col" class="text-end">Franchise</th>
                    <th scope="col" class="text-end">Tarif annuel</th>
                    <th scope="col">État</th>
                    <th scope="col" class="text-end">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="g" items="${garanties}">
                    <tr>
                        <td><code><c:out value="${g.code}"/></code></td>
                        <td><c:out value="${g.nom}"/></td>
                        <td class="text-end"><fmt:formatNumber value="${g.plafond}" minFractionDigits="2"
                                                               maxFractionDigits="2"/> €</td>
                        <td class="text-end"><fmt:formatNumber value="${g.franchise}" minFractionDigits="2"
                                                               maxFractionDigits="2"/> €</td>
                        <td class="text-end"><fmt:formatNumber value="${g.tarifAnnuel}" minFractionDigits="2"
                                                               maxFractionDigits="2"/> €</td>
                        <td>
                            <c:choose>
                                <c:when test="${g.actif}"><span class="badge text-bg-success">Active</span></c:when>
                                <c:otherwise><span class="badge text-bg-secondary">Désactivée</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="text-end">
                            <div class="d-flex justify-content-end gap-2">
                                <a class="btn btn-sm btn-outline-primary"
                                   href="${ctx}/agent/garanties/${g.id}/modifier">Modifier</a>
                                <c:if test="${not g.actif}">
                                    <form method="post" action="${ctx}/agent/garanties/${g.id}/reactiver" class="m-0">
                                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                                        <button type="submit" class="btn btn-sm btn-outline-success">Réactiver</button>
                                    </form>
                                </c:if>
                                <form method="post" action="${ctx}/agent/garanties/${g.id}/supprimer" class="m-0">
                                    <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                                    <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
