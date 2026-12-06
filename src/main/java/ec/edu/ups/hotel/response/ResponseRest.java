package ec.edu.ups.hotel.response;

import java.util.ArrayList;
import java.util.List;

public class ResponseRest<T> {
    private List<T> data = new ArrayList<>();
    private List<ErrorRest> errors = new ArrayList<>();

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    public List<ErrorRest> getErrors() {
        return errors;
    }

    public void setErrors(List<ErrorRest> errors) {
        this.errors = errors;
    }
}
