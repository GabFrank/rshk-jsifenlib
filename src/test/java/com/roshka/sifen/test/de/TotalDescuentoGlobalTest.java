package com.roshka.sifen.test.de;

import com.roshka.sifen.core.SifenConfig;
import com.roshka.sifen.core.fields.request.de.*;
import com.roshka.sifen.core.types.CMondT;
import com.roshka.sifen.core.types.TTiDE;
import com.roshka.sifen.core.types.TTImp;
import com.roshka.sifen.core.types.TiAfecIVA;
import com.roshka.sifen.internal.ctx.GenerationCtx;
import org.junit.Assert;
import org.junit.Test;

import javax.xml.soap.MessageFactory;
import javax.xml.soap.SOAPElement;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * dDescGloItem (EA004) es unitario: el total de descuento global (F033) tiene que multiplicarlo por
 * la cantidad, como hace con dDescItem. Sin eso, con cantidad mayor a 1 el dPorcDescTotal sale mal y
 * SIFEN rechaza con 1862.
 */
public class TotalDescuentoGlobalTest {

    @Test
    public void elTotalMultiplicaElDescuentoUnitarioPorLaCantidad() throws Exception {
        // Factura real de bodega rechazada con 1862: 8 latas a 5000 con 45,875 de descuento cada una.
        TgTotSub tot = totales(
                item("5000", "8", "45.875"),
                item("3000", "1", "27.6"));

        Assert.assertEquals(0, new BigDecimal("394.6").compareTo(tot.getdTotDescGlotem()));
        Assert.assertEquals(0, new BigDecimal("394.6").compareTo(tot.getdDescTotal()));
        Assert.assertEquals(0, new BigDecimal("0.92").compareTo(tot.getdPorcDescTotal()));
    }

    @Test
    public void conCantidadUnoNoCambia() throws Exception {
        TgTotSub tot = totales(item("7500", "1", "69"), item("2000", "1", "18.4"));

        Assert.assertEquals(0, new BigDecimal("87.4").compareTo(tot.getdTotDescGlotem()));
        Assert.assertEquals(0, new BigDecimal("0.92").compareTo(tot.getdPorcDescTotal()));
    }

    /** Sin descuento global dDescGloItem queda null: es el caso de toda factura sin descuento. */
    @Test
    public void unItemSinDescuentoGlobalNoRevienta() throws Exception {
        TgCamItem sinDescuento = item("4000", "3", "0");
        sinDescuento.getgValorItem().getgValorRestaItem().setdDescGloItem(null);

        TgTotSub tot = totales(sinDescuento, item("3000", "2", "27.6"));

        Assert.assertEquals(0, new BigDecimal("55.2").compareTo(tot.getdTotDescGlotem()));
    }

    private static TgCamItem item(String precio, String cantidad, String descuentoUnitario) {
        TgValorRestaItem resta = new TgValorRestaItem();
        resta.setdDescGloItem(new BigDecimal(descuentoUnitario));
        TgValorItem valor = new TgValorItem();
        valor.setdPUniProSer(new BigDecimal(precio));
        valor.setgValorRestaItem(resta);
        TgCamIVA iva = new TgCamIVA();
        iva.setiAfecIVA(TiAfecIVA.GRAVADO);
        iva.setdPropIVA(BigDecimal.valueOf(100));
        iva.setdTasaIVA(BigDecimal.valueOf(10));
        TgCamItem item = new TgCamItem();
        item.setdCantProSer(new BigDecimal(cantidad));
        item.setgValorItem(valor);
        item.setgCamIVA(iva);
        return item;
    }

    private static TgTotSub totales(TgCamItem... items) throws Exception {
        SOAPElement raiz = MessageFactory.newInstance().createMessage().getSOAPBody().addChildElement("DE");
        GenerationCtx ctx = GenerationCtx.getDefaultFromConfig(new SifenConfig());
        List<TgCamItem> lista = new ArrayList<>();
        for (TgCamItem item : items) {
            SOAPElement el = raiz.addChildElement("gCamItem");
            item.getgValorItem().setupSOAPElements(el, TTiDE.FACTURA_ELECTRONICA, null, TTImp.IVA,
                    item.getdCantProSer(), CMondT.PYG);
            item.getgCamIVA().setupSOAPElements(ctx, el, CMondT.PYG,
                    item.getgValorItem().getgValorRestaItem().getdTotOpeItem());
            lista.add(item);
        }
        TgDtipDE dtip = new TgDtipDE();
        dtip.setgCamItemList(lista);
        TgOpeCom ope = new TgOpeCom();
        ope.setiTImp(TTImp.IVA);
        ope.setcMoneOpe(CMondT.PYG);
        TgTotSub tot = new TgTotSub();
        tot.setupSOAPElements(raiz, TTiDE.FACTURA_ELECTRONICA, dtip, ope);
        return tot;
    }
}
