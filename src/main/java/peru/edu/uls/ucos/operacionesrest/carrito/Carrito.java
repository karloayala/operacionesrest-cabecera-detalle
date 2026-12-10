package peru.edu.uls.ucos.operacionesrest.carrito;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import peru.edu.uls.ucos.operacionesrest.cliente.Cliente;
import peru.edu.uls.ucos.operacionesrest.detallecarrito.DetalleCarrito;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Entidad que representa el carrito de compras de un cliente.
// Cada cliente tiene como máximo un carrito ACTIVO; al generar el pedido pasa a PROCESADO.
@Entity
@Table(name = "carritos")
public class Carrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @PrePersist
    protected void asignarFechaAutomaticamente() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCarrito estado = EstadoCarrito.ACTIVO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @JsonIgnore
    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleCarrito> detalles = new ArrayList<>();

    public Carrito() {}

    public Carrito(EstadoCarrito estado, Cliente cliente) {
        fechaCreacion = LocalDateTime.now();
        this.estado = estado;
        this.cliente = cliente;
    }

    public void agregarDetalle(DetalleCarrito detalle) {
        detalles.add(detalle);
        detalle.setCarrito(this);
    }

    // Quita la línea del carrito; orphanRemoval se encarga de borrarla de la base de datos.
    public void eliminarDetalle(DetalleCarrito detalle) {
        detalles.remove(detalle);
    }

    // Busca si el producto ya está en el carrito para sumar la cantidad en vez de duplicar la línea.
    public Optional<DetalleCarrito> buscarDetallePorProducto(Long productoId) {
        return detalles.stream()
                .filter(detalle -> detalle.getProducto().getId().equals(productoId))
                .findFirst();
    }

    public boolean estaActivo() {
        return estado == EstadoCarrito.ACTIVO;
    }

    // Suma de cantidad * precio unitario de todas las líneas.
    public double calcularTotal() {
        return detalles.stream()
                .mapToDouble(detalle -> detalle.getCantidad() * detalle.getPrecioUnitario())
                .sum();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public EstadoCarrito getEstado() { return estado; }
    public void setEstado(EstadoCarrito estado) { this.estado = estado; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public List<DetalleCarrito> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleCarrito> detalles) { this.detalles = detalles; }
}
