package ec.edu.ups.hotel.response;

public class ErrorRest {
    private int codigo;
    private String mensaje;
    private String campo;

    public ErrorRest() {
    }

    public ErrorRest(int codigo, String mensaje, String campo) {
        this.codigo = codigo;
        this.mensaje = mensaje;
        this.campo = campo;
    }

    public int getCodigo() {
        return codigo;
    }

    public void setCodigo(int codigo) {
        this.codigo = codigo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getCampo() {
        return campo;
    }

    public void setCampo(String campo) {
        this.campo = campo;
    }
}
