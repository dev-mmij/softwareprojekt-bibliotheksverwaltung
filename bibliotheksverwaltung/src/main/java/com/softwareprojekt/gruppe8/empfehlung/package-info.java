/**
 * Persönliche Buchempfehlungen, ähnlich den "For You"-Seiten moderner Social-Media-Plattformen.
 * Berechnung der Empfehlungen aus Lieblingsgenres, dem Feedback zu bisherigen Empfehlungen und gefolgten Autoren,
 * Anzeige als Karten sowie Einstellung der Empfehlungsparameter durch Admins.
 *
 * <h2>Entwurfsentscheidungen</h2>
 * <ul>
 *     <li><b>Inhaltsbasiert statt kollaborativ:</b> Empfehlungen entstehen aus Genres und Autoren der bewerteten Bücher,
 *     nicht aus dem Verhalten ähnlicher Benutzer. Bei wenigen Benutzern hätte ein kollaborativer Ansatz kaum Daten.
 *     Die Lieblingsgenres sorgen dafür, dass schon die ersten Empfehlungen grob zum Benutzer und seinen Interessen passen.</li>
 *     <li><b>Algorithmus ohne Spring und Datenbank:</b> Der Algorithmus arbeitet nur mit eigenen Records, die sich über
 *     IDs auf die Entitäten beziehen. Dadurch betreffen Änderungen an den Entitäten
 *     anderer Bereiche nicht den Algorithmus selbst, sondern vor allem die Services.</li>
 *     <li><b>Profil wird nicht gespeichert:</b> Das Interessenprofil wird für jede Runde neu aus dem Verlauf berechnet.
 *     So ist es nie veraltet, und geänderte Parameter wirken ab der nächsten Runde.</li>
 *     <li><b>Feedback pro Buch:</b> Das Feedback (Daumen hoch oder runter) wird nicht an der einzelnen Empfehlung
 *     gespeichert, sondern pro Benutzer und Buch in {@code Empfehlungsfeedback}. Eine Empfehlung hält nur fest, welches
 *     Buch wann und warum angezeigt wurde. So hat jedes Buch genau eine aktuelle Bewertung, die auch bei einer erneuten
 *     Empfehlung erhalten bleibt. Gespeichert werden nur Daumen hoch und runter; ein zurückgenommenes Feedback wird
 *     gelöscht. Das Feedback ist unabhängig von den Bewertungen im Katalog und nur für die Empfehlungen sichtbar.</li>
 *     <li><b>Verfall in Karten statt in Tagen:</b> Ältere Bewertungen zählen nach {@code HALBWERTSZEIT_BEWERTUNG} Karten
 *     nur noch halb so stark. Entscheidend ist, wie viele Empfehlungen seit der Bewertung gezeigt wurden. Eine erneute
 *     Anzeige des Buches macht eine alte Bewertung nicht wieder aktuell, erst eine neue Bewertung.</li>
 *     <li><b>Entdeckungsplätze:</b> Pro Runde werden Plätze für Bücher aus unbekannten Genres und von unbekannten Autoren
 *     reserviert, damit der Benutzer nicht nur Bekanntes sieht.</li>
 *     <li><b>Vielfalt mit weichen Grenzen:</b> Pro Runde gibt es Höchstgrenzen je Autor und je Genre. Bei Genres zählt nur
 *     das stärkste Genre eines Buches. Die Grenze von 3 Büchern pro Genre ist bewusst niedrig gewählt, damit auch bei
 *     wenigen gut bewerteten Genres Abwechslung entsteht. Hält kein Kandidat die Grenzen ein, wird der beste verbleibende
 *     gewählt, statt Karten leer zu lassen.</li>
 *     <li><b>Nachvollziehbare Begründungen:</b> Jede Empfehlung erhält eine regelbasierte Begründung. Die Formulierung
 *     liegt hinter dem Interface {@code BegruendungsFormulierer} und ist damit austauschbar, z.B. für eine Weiterentwicklung
 *     mit Sprachmodell-gestützten Ansätzen.</li>
 *     <li><b>Einstellbare Parameter:</b> Alle einstellbaren Parameter sind als Enum mit Grenzen und Schrittweite definiert und von
 *     Admins ohne Neustart änderbar. Fehlende Parameter werden beim Start automatisch angelegt. Bei neuen Enum-Werten ist
 *     eine Anpassung der von Hibernate erzeugten Check-Constraint nötig.</li>
 * </ul>
 * <h2>Bekannte Grenzen</h2>
 * <ul>
 *     <li><b>Bewertung aller Bücher:</b> Der Katalog wird im {@code BuchInfoCache} zwischengespeichert und höchstens
 *     alle fünf Minuten neu geladen, sodass Katalogänderungen mit dieser Verzögerung sichtbar werden. Jede Runde bewertet
 *     aber weiterhin alle Bücher im Speicher. Bei sehr vielen Büchern müssten Kandidaten vorab in der Datenbank
 *     gefiltert werden.</li>
 *     <li><b>Rundengrenzen:</b> Runden werden nicht als eigene Einheit gespeichert. Beim Neuladen werden die zehn
 *     neuesten Empfehlungen gezeigt. Ist die letzte Runde kleiner gewesen, erscheinen auch Karten der vorherigen.</li>
 *     <li><b>Schemaänderungen:</b> Neue Enum-Werte oder Pflichtspalten erfordern gegebenenfalls manuelle Anpassungen.</li>
 *     <li><b>Entdeckungsplätze:</b> Ein Genre oder Autor gilt dauerhaft als bekannt, sobald es ein Ereignis dazu gibt,
 *     auch wenn die Bewertung durch den Verfall kaum noch zählt. Bei wenigen Genres finden sich für sehr aktive Benutzer
 *     daher irgendwann keine Entdeckungen mehr, und die Plätze werden normal besetzt.</li>
 * </ul>
 *
 * @author Niklas Prell
 */

package com.softwareprojekt.gruppe8.empfehlung;