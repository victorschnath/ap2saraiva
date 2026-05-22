package service;

import adapter.DatabaseStorage;
import domain.EntityInterface;
import domain.Product;

import java.util.ArrayList;

public class ProductService extends BaseService {
    public ProductService() {
        this.armazenamento = new DatabaseStorage<>(Product.class);
    }

    public ArrayList<Product> listProducts() {
        ArrayList<Product> products = new ArrayList<>();
        for (EntityInterface entity : this.armazenamento.listAll()) {
            products.add((Product) entity);
        }
        return products;
    }
}
