/**
 * Zentraler Buchkatalog der Plattform inklusive Suche, Filterung, Buchdetailseiten,
 * Buch-Upload sowie dem vollständigen Autoren-Lebenszyklus (Folgen, Verifizierung und Profilpflege).
 *
 * <h2>Entwurfsentscheidungen</h2>
 * <ul>
 *     <li><b>Gewichtetes Relevanz-Ranking und Fehlertoleranz:</b> Die Katalogsuche in {@code KatalogSuchAlgorithmus}
 *     kombiniert eine Multi-Token-Suche über Titel, Autoren, Verlag, ISBN und Beschreibung mit einem
 *     gewichteten Punktesystem. Exakte Treffer und Präfixe im Titel oder bei normalisierten ISBNs werden deutlich
 *     höher bewertet als Teilstring-Treffer im Klappentext. Zusätzlich gleicht eine auf der Levenshtein-Distanz
 *     basierende Ähnlichkeitsprüfung Tippfehler aus, während gute Bewertungen als leichter Tie-Breaker dienen.</li>
 *     <li><b>Entkopplung von Katalog und Benutzerkonto beim Folgen von Autoren:</b> Statt einer bidirektionalen
 *     {@code @ManyToMany}-Beziehung zwischen {@code User} und {@code Autor} wird die Beziehung über die eigenständige
 *     Entität {@code AutorFollow} abgebildet. Dadurch bleiben die Domänen {@code konto} und {@code katalog} sauber
 *     entkoppelt, Merge-Konflikte werden vermieden und Follower-Zahlen lassen sich performant per Count-Query
 *     ermitteln, ohne Collections in den Speicher zu laden.</li>
 *     <li><b>Rollenbasierter Autoren-Workflow:</b> Verifizierungsanträge werden am Benutzerkonto verwaltet und
 *     durch Admins in {@code AdminAutorenView} geprüft. Bei Annahme vergibt {@code AutorVerifizierungService}
 *     automatisch die Rolle {@code AUTHOR} und verknüpft das Konto mit der entsprechenden {@code Autor}-Entität,
 *     wodurch die Profilbearbeitung direkt auf {@code AutorDetailsView} freigeschaltet wird.</li>
 *     <li><b>Eager Fetching über EntityGraphs:</b> Um {@code LazyInitializationException} in den Vaadin-Views sowie
 *     N+1-Query-Probleme beim Rendern der Katalogkarten zu vermeiden, lädt {@code BuchRepository} verknüpfte
 *     Autoren, Genres und Verlage gezielt über {@code @EntityGraph}.</li>
 *     <li><b>View-orientierte UI-Komponentenstruktur:</b> Wiederverwendbare Vaadin-Komponenten sind unter
 *     {@code views.components} nach ihrer jeweiligen Ziel-Ansicht ({@code katalog}, {@code buchdetails},
 *     {@code autor}, {@code buchhochladen}) gruppiert, um die Wartbarkeit bei wachsender Komponentenanzahl
 *     sicherzustellen.</li>
 *     <li><b>Lokales Static Resource Serving für Buchcover:</b> Um externe API-Latenz und Rate-Limits zu vermeiden,
 *     werden vorhandene Buchcover anhand der normalisierten ISBN direkt über Spring Boots
 *     {@code ResourceHandlerRegistry} aus {@code static/images/covers/} ausgeliefert. Nur für Bücher ohne lokales
 *     Cover greift ein automatischer Fallback auf die OpenLibrary-API bzw. ein lokales Platzhalterbild.</li>
 * </ul>
 * <h2>Bekannte Grenzen</h2>
 * <ul>
 *     <li><b>In-Memory-Filterung und Scoring:</b> Aktuell werden alle Bücher beim Öffnen des Katalogs geladen und
 *     im Speicher gefiltert sowie bewertet. Für die aktuelle Kataloggröße sorgt dies für verzögerungsfreie
 *     Live-Suche; bei sehr großen Datenbeständen müsste die Vorfilterung und Ähnlichkeitssuche (z.B. über
 *     PostgreSQL {@code pg_trgm}) auf die Datenbank verlagert werden.</li>
 *     <li><b>Statische Katalog-Initialisierung:</b> Der Katalogbestand in {@code KatalogView} wird beim Betreten
 *     der View geladen. Änderungen durch parallele Uploads anderer Benutzer werden erst beim Neuladen der Ansicht
 *     sichtbar.</li>
 * </ul>
 *
 * @author Marco Mijatovic
 */
package com.softwareprojekt.gruppe8.katalog;