package com.rahim.cinemawall;

/** Curated landscape artwork for featured movie and series screens.
 * Artwork is served by TMDB's image CDN / Nuvio's curated image assets.
 */
public final class Wallpapers {
    private Wallpapers() {}

    public static final String[] TITLES = new String[] {
        "Dune Collection",
        "Dragon Ball Collection",
        "Don't Breathe Collection",
        "Enola Holmes Collection"
    };

    public static final String[] URLS = new String[] {
        "https://image.tmdb.org/t/p/original/HScQCcEd3yucY3XYRCnkRzl7Gp.jpg",
        "https://image.tmdb.org/t/p/original/fahk0Fu7VUUfK6IkTt1R3waOD9F.jpg",
        "https://image.tmdb.org/t/p/original/i5ECrR2zT7GQl0J8WdyGTm9D6d6.jpg",
        "https://imkaptain.github.io/nuvio-assets/assets/images/684543b2.webp"
    };
}
