#target photoshop
app.displayDialogs = DialogModes.NO;
var root = "D:/个人创作/mod";
var logFile = new File(root + "/texture-work/drafts/ps_edit_log.txt");
function log(msg) { logFile.open("a"); logFile.writeln(msg); logFile.close(); }
function paintFresh(doc, layerName, runs) {
    app.activeDocument = doc;
    doc.selection.deselect();
    for (var i = doc.artLayers.length - 1; i >= 0; i--) { if (doc.artLayers[i].name == layerName) { doc.artLayers[i].remove(); } }
    var layer = doc.artLayers.add(); layer.name = layerName; doc.activeLayer = layer;
    for (var i = 0; i < runs.length; i++) {
        var r = runs[i]; var x = r[0], y = r[1], w = r[2], h = r[3], hex = r[4];
        doc.selection.select([[x,y],[x+w,y],[x+w,y+h],[x,y+h]], SelectionType.REPLACE, 0, false);
        var c = new SolidColor(); c.rgb.hexValue = hex;
        doc.selection.fill(c, ColorBlendMode.NORMAL, 100, false);
    }
    doc.selection.deselect();
}
try {
    log("START thin horizontal bolt " + new Date());
    var idleDoc = app.activeDocument;
    paintFresh(idleDoc, "Front - Charging Core", [[8,4,1,1,"fff2b0"],[9,4,3,1,"ffd84a"],[12,4,1,1,"fff2b0"],[5,5,3,1,"ffd84a"],[8,5,1,1,"fff2b0"],[9,5,1,1,"ffd84a"],[3,6,2,1,"ffd84a"],[5,6,1,1,"fff2b0"],[6,6,2,1,"ffd84a"],[7,7,1,1,"ffd84a"],[8,7,1,1,"fff2b0"],[9,7,3,1,"ffd84a"],[12,7,1,1,"fff2b0"]]);
    var psdOpts = new PhotoshopSaveOptions(); psdOpts.layers = true; psdOpts.embedColorProfile = true;
    var pngOpts = new PNGSaveOptions(); pngOpts.compression = 9;
    idleDoc.saveAs(new File(root + "/texture-work/drafts/front_charge.psd"), psdOpts, true, Extension.LOWERCASE);
    idleDoc.saveAs(new File(root + "/texture-work/drafts/front_charge.png"), pngOpts, true, Extension.LOWERCASE);
    log("IDLE SAVED thin; layers=" + idleDoc.layers.length);
    var activeDoc = app.open(new File(root + "/texture-work/reference/infusing_factory/infusing_factory_front_active.png"));
    paintFresh(activeDoc, "Front - Charging Core (Active)", [[8,4,1,1,"fff9dc"],[9,4,3,1,"ffea6a"],[12,4,1,1,"fff9dc"],[5,5,3,1,"ffea6a"],[8,5,1,1,"fff9dc"],[9,5,1,1,"ffea6a"],[3,6,2,1,"ffea6a"],[5,6,1,1,"fff9dc"],[6,6,2,1,"ffea6a"],[7,7,1,1,"ffea6a"],[8,7,1,1,"fff9dc"],[9,7,3,1,"ffea6a"],[12,7,1,1,"fff9dc"]]);
    activeDoc.saveAs(new File(root + "/texture-work/drafts/front_charge_active.psd"), psdOpts, true, Extension.LOWERCASE);
    activeDoc.saveAs(new File(root + "/texture-work/drafts/front_charge_active.png"), pngOpts, true, Extension.LOWERCASE);
    activeDoc.close(SaveOptions.DONOTSAVECHANGES);
    app.activeDocument = idleDoc;
    log("ACTIVE SAVED thin; DONE");
} catch (e) { log("ERROR: " + e.message + " line " + e.line); }
