/**
 * Persönliche Buchempfehlungen, ähnlich den "For You"-Seiten moderner Social-Media-Plattformen.
 * Berechnung der Empfehlungen aus Lieblingsgenres, Bewertungen und gefolgten Autoren, Anzeige als Karten
 * sowie Einstellung der Empfehlungsparameter durch Admins.
 *
 * <h2>Entwurfsentscheidungen</h2>
 * <ul>
 *     <li><b>Inhaltsbasiert statt kollaborativ:</b> Empfehlungen entstehen aus Genres und Autoren der bewerteten Bücher,
 *     nicht aus dem Verhalten ähnlicher Benutzer. Bei wenigen Benutzern hätte ein kollaborativer Ansatz kaum Daten.
 *     Die Lieblingsgenres sorgen dafür, dass schon die ersten Empfehlungen grob zum Benutzer und seinen Interessen passen.</li>
 *     <li><b>Algorithmus ohne Spring und Datenbank:</b> Der Algorithmus arbeitet nur mit eigenen Records, die sich über
 *     IDs auf die Entitäten beziehen. Dadurch betreffen Änderungen an den Entitäten
 *     anderer Bereiche nur den {@code EmpfehlungService}.</li>
 *     <li><b>Profil wird nicht gespeichert:</b> Das Interessenprofil wird für jede Runde neu aus dem Verlauf berechnet.
 *     So ist es nie veraltet, und geänderte Parameter wirken ab der nächsten Runde.</li>
 *     <li><b>Verfall in Karten statt in Tagen:</b> Ältere Bewertungen zählen nach {@code HALBWERTSZEIT_BEWERTUNG} Karten
 *     nur noch halb so stark. Entscheidend ist, wie viele Empfehlungen seit der letzten Anzeige des bewerteten Buches gezeigt wurden.</li>
 *     <li><b>Entdeckungsplätze:</b> Pro Runde werden Plätze für Bücher aus unbekannten Genres oder von unbekannten Autoren
 *     reserviert, damit der Benutzer nicht nur Bekanntes sieht.</li>
 *     <li><b>Vielfalt mit weichen Grenzen:</b> Pro Runde gibt es Höchstgrenzen je Autor und je Genre. Bei Genres zählt nur
 *     das stärkste Genre eines Buches. Die Grenze von 3 Büchern pro Genre ist bewusst niedrig gewählt, damit auch bei
 *     wenigen gut bewerteten Genres Abwechslung entsteht. Hält kein Kandidat die Grenzen ein, wird der beste verbleibende
 *     gewählt, statt Karten leer zu lassen.</li>
 *     <li><b>Nachvollziehbare Begründungen:</b> Jede Empfehlung erhält eine regelbasierte Begründung. Die Formulierung
 *     liegt hinter dem Interface {@code BegruendungsFormulierer} und ist damit austauschbar, z.B. für eine Weiterentwicklung
 *     mit Sprachmodell-gestützten Ansätzen.</li>
 *     <li><b>Bewertung gilt für das Buch:</b> Wird ein Buch bewertet, wird die Bewertung auf alle Empfehlungen desselben
 *     Buches übertragen, damit es im Verlauf nur eine aktuelle Bewertung pro Buch gibt.</li>
 *     <li><b>Einstellbare Parameter:</b> Alle Stellschrauben sind als Enum mit Grenzen und Schrittweite definiert und von
 *     Admins ohne Neustart änderbar. Fehlende Parameter werden beim Start automatisch angelegt. Bei neuen Enum-Werten ist
 *     eine Anpassung der von Hibernate erzeugten Check-Constraint nötig.</li>
 * </ul>
 * <h2>Bekannte Grenzen</h2>
 * <ul>
 *     <li><b>Laden des Katalogs:</b> Jede Runde bewertet alle Bücher im Speicher. Für die aktuelle Kataloggröße
 *     ist das unkritisch. Bei sehr vielen Büchern müssten Kandidaten vorab in der Datenbank gefiltert werden.</li>
 *     <li><b>Rundengrenzen:</b> Runden werden nicht als eigene Einheit gespeichert. Beim Neuladen werden die zehn
 *     neuesten Empfehlungen gezeigt. Ist die letzte Runde kleiner gewesen, erscheinen auch Karten der vorherigen.</li>
 *     <li><b>Alter einer Bewertung:</b> Der Verfall zählt ab der letzten Anzeige eines Buches, nicht ab dem
 *     Zeitpunkt der Bewertung, da dieser nicht getrennt gespeichert wird.</li>
 *     <li><b>Schemaänderungen:</b> Neue Enum-Werte oder Pflichtspalten erfordern gegebenenfalls manuelle Anpassungen.</li>
 *  </ul>
 *
 * @author Niklas Prell
 */

package com.softwareprojekt.gruppe8.empfehlung;