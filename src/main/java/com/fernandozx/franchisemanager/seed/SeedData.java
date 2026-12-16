package com.fernandozx.franchisemanager.seed;

import java.util.List;
import java.util.Map;

/**
 * Datos de prueba de desarrollo para sucursales y productos. Las franquicias salen de
 * {@link FranchiseSeeder#FRANCHISE_NAMES}. Todo es determinista, de modo que el seed
 * es repetible e idempotente.
 */
final class SeedData {

    /** Sucursales que se crean en cada franquicia. */
    static final List<String> BRANCH_NAMES = List.of("Sucursal Centro", "Sucursal Norte");

    /** Productos de cada franquicia; se ofrecen en todas sus sucursales. */
    static final Map<String, List<String>> PRODUCTS_BY_FRANCHISE = Map.ofEntries(
            Map.entry("Burger Planet", List.of("Hamburguesa Clásica", "Papas Fritas", "Malteada de Vainilla")),
            Map.entry("Pizza Nostra", List.of("Pizza Margarita", "Pizza Pepperoni", "Lasaña")),
            Map.entry("Taco Fiesta", List.of("Taco al Pastor", "Burrito de Pollo", "Nachos con Queso")),
            Map.entry("Sushi Zen", List.of("Roll California", "Nigiri de Salmón", "Sopa Miso")),
            Map.entry("Café Andino", List.of("Café Americano", "Capuchino", "Croissant")),
            Map.entry("Pollo Dorado", List.of("Pollo Frito", "Alitas Picantes", "Ensalada Coleslaw")),
            Map.entry("Arepa House", List.of("Arepa de Queso", "Arepa Reina Pepiada", "Patacón")),
            Map.entry("Green Bowl", List.of("Bowl de Quinoa", "Ensalada César", "Jugo Verde")),
            Map.entry("Dulce Tentación", List.of("Torta de Chocolate", "Cheesecake", "Brownie")),
            Map.entry("Mar y Tierra", List.of("Filete de Res", "Camarones al Ajillo", "Ceviche")),
            Map.entry("La Parrilla Criolla", List.of("Churrasco", "Chorizo Criollo", "Morcilla")),
            Map.entry("Wok Express", List.of("Arroz Chaufa", "Chow Mein", "Rollitos Primavera")),
            Map.entry("Panadería La Espiga", List.of("Pan Baguette", "Pan de Queso", "Pastel de Pollo")),
            Map.entry("Helados Polar", List.of("Helado de Fresa", "Helado de Chocolate", "Paleta de Mango")),
            Map.entry("Empanadas Don Julio", List.of("Empanada de Carne", "Empanada de Pollo", "Empanada de Queso"))
    );

    private SeedData() {
    }

    /**
     * Stock determinista entre 10 y 99. Dentro de una misma sucursal los productos
     * tienen stocks distintos, así siempre hay un único producto con más stock.
     */
    static int stockFor(int franchiseIndex, int branchIndex, int productIndex) {
        return 10 + (franchiseIndex * 7 + branchIndex * 13 + productIndex * 5) % 90;
    }
}
